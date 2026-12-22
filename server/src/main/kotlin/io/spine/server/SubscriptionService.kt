/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server

import com.google.common.collect.ImmutableList
import com.google.common.collect.ImmutableSet
import com.google.common.collect.ImmutableSortedSet
import com.google.protobuf.Message
import io.grpc.BindableService
import io.grpc.stub.ServerCallStreamObserver
import io.grpc.stub.StreamObserver
import io.spine.annotation.VisibleForTesting
import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Subscriptions
import io.spine.client.Target
import io.spine.client.ThreadSafeObserver
import io.spine.client.Topic
import io.spine.client.grpc.SubscriptionServiceGrpc
import io.spine.core.ActorContext
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.Response
import io.spine.core.Responses.ok
import io.spine.core.TenantId
import io.spine.grpc.StreamObservers
import io.spine.grpc.StreamObservers.forwardErrorsOnly
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.logging.WithLogging
import io.spine.server.app.RefusedRequest
import io.spine.server.stand.Stand
import io.spine.server.stand.SubscriptionCallback
import io.spine.server.stand.SubscriptionCallback.forwardingTo
import io.spine.server.stand.UnsupportedRequestException
import io.spine.server.transport.Statuses
import io.spine.system.server.event.SubscriptionServiceFailed
import io.spine.system.server.event.SubscriptionTenantNotExpected
import io.spine.system.server.event.SubscriptionTenantNotSpecified
import io.spine.system.server.event.SubscriptionValidationFailed
import io.spine.system.server.event.TopicTenantNotExpected
import io.spine.system.server.event.TopicTenantNotSpecified
import io.spine.system.server.event.TopicValidationFailed
import io.spine.system.server.event.UnknownSubscriptionActivationRequested
import io.spine.system.server.event.UnknownSubscriptionCancellationRequested
import io.spine.system.server.event.UnsupportedTopicReceived
import io.spine.type.TypeName
import io.spine.validation.Validate
import io.spine.validation.ValidationError
import io.spine.validation.ViolationText
import java.util.Optional
import java.util.SortedMap
import java.util.SortedSet
import java.util.TreeMap
import java.util.TreeSet
import kotlin.jvm.optionals.getOrNull

/**
 * The `SubscriptionService` provides an asynchronous way to fetch read-side state
 * from the server.
 *
 * A request that cannot be served fails the call with a status that carries only
 * the [kind][io.spine.core.ErrorCase] of the problem, which the client obtains with
 * [StreamObservers.errorCaseOf(Throwable)][StreamObservers.errorCaseOf].
 * The details of the problem stay on the server side.
 *
 * The service serves the requests with the Bounded Contexts of an [Application].
 * The topic of a request to a multi-tenant context must have a tenant registered in
 * the [tenant index][Application.tenantIndex] of the application, and the topic of
 * a request to a single-tenant context must have no tenant.
 *
 * A target of an entity type is served by the Bounded Context that has the entities of
 * the type. A target of an event type is served by every Bounded Context of the application
 * whose tenancy fits the topic: by the multi-tenant contexts for a topic with a tenant, and by
 * the single-tenant contexts for a topic without one. Each such context streams the events
 * of the type posted in it, but not the events that came to it from other contexts, so
 * the subscriber gets each event once. A topic with a target of an event type is refused if
 * no context fits it.
 *
 * The events that a [ThirdPartyContext][io.spine.server.integration.ThirdPartyContext]
 * emits reach no subscriber. They are input for the Bounded Contexts that take them, and
 * the subscriber gets what these contexts make of them: the events they post in reaction, and
 * the states of their entities.
 *
 * The targets of a topic may be served by different Bounded Contexts. The service then
 * keeps the subscription in each of them, streams the updates of all of them to the client
 * that activates the subscription, and cancels the subscription in all of them.
 *
 * The entity states and the events of an update pass the
 * [read-side filters][io.spine.server.stand.ReadSideFilter] of the Bounded Context
 * that delivers the update, and then the filters of the application.
 *
 * Once a subscription is active, the service sends the headers of the response to the call that
 * activates it, before any update. This way the client knows that it misses no updates from now on.
 * The headers are sent early only if the service is added to a [GrpcContainer] or a [Server].
 * Otherwise, they come with the first update.
 *
 * The stream of updates of a subscription completes when the subscription is cancelled.
 * If the gRPC call that activated the subscription is cancelled instead, for example, because
 * its client is gone, the service cancels the subscription.
 *
 * For synchronous read-side updates please see [QueryService].
 */
public class SubscriptionService private constructor(
    private val types: TypeDictionary,
    application: Application
) : SubscriptionServiceGrpc.SubscriptionServiceImplBase(), WithLogging {

    private val subscriptions = SubscriptionImpl(this, types, application)
    private val activation = ActivationImpl(this, types, application)
    private val cancellation = CancellationImpl(this, types, application)

    /**
     * Executes the given action using a [ThreadSafeObserver] over the given observer.
     *
     * @param S The type of objects accepted by the observers.
     * @param observer An observer for handling the request.
     * @param errorMessage The error message to be put into a log if an exception occurs when
     *   running the action.
     * @param action The code to execute.
     */
    @Suppress("TooGenericExceptionCaught") // Any failure must reach the client as an error.
    private fun <S : Any> runThreadSafe(
        observer: StreamObserver<S>,
        errorMessage: String,
        action: (ThreadSafeObserver<S>) -> Unit
    ) {
        val safeObserver = ThreadSafeObserver(observer)
        try {
            action(safeObserver)
        } catch (e: Exception) {
            atError.withCause(e).log { errorMessage }
            safeObserver.onError(Statuses.failure(INTERNAL_ERROR))
        }
    }

    override fun subscribe(topic: Topic, observer: StreamObserver<Subscription>) {
        atDebug.log { "Creating the subscription to the topic: `$topic`." }
        runThreadSafe(observer, "Error processing subscription request.") { safeObserver ->
            subscriptions.serve(topic, safeObserver, null)
        }
    }

    override fun activate(
        subscription: Subscription,
        observer: StreamObserver<SubscriptionUpdate>
    ) {
        atDebug.log { "Activating the subscription: `$subscription`." }
        // Several contexts may deliver updates to the stream. The guard keeps an update that
        // one of them delivers while another one fails from coming after the error.
        runThreadSafe(
            GuardedObserver(observer),
            "Error activating the subscription."
        ) { safeObserver ->
            val callback = HoldingCallback(forwardingTo(safeObserver))
            releaseOnCancel(observer, subscription, callback)
            val responseObserver = forwardErrorsOnly<Response>(safeObserver)
            activation.serve(subscription, responseObserver, callback)
        }
    }

    /**
     * Makes the cancellation of the gRPC call that activates the subscription cancel
     * the subscription.
     *
     * The call is cancelled when its client cancels it or goes away without cancelling
     * the subscription, for example, because the client process stops or the connection
     * drops. The subscription is then cancelled in the Bounded Contexts where the given
     * callback serves it.
     *
     * Does nothing if the observer does not belong to a gRPC call, or if the cancellation
     * handler of the call can no longer be set.
     */
    private fun releaseOnCancel(
        observer: StreamObserver<SubscriptionUpdate>,
        subscription: Subscription,
        callback: SubscriptionCallback
    ) {
        val call = observer as? ServerCallStreamObserver<SubscriptionUpdate> ?: return
        try {
            call.setOnCancelHandler { activation.release(subscription, callback) }
        } catch (e: IllegalStateException) {
            atDebug.withCause(e).log {
                "Unable to set the cancellation handler of the call that activates" +
                        " the subscription `${subscription.id.value}`."
            }
        }
    }

    override fun cancel(subscription: Subscription, observer: StreamObserver<Response>) {
        atDebug.log {
            "Incoming cancel request for the subscription topic: `$subscription`."
        }
        runThreadSafe(observer, "Error processing cancel subscription request.") { safeObserver ->
            cancellation.serve(subscription, safeObserver, null)
        }
    }

    /**
     * Searches for the Bounded Context that provides the messages of the target type.
     *
     * @param target The type which may be available through this subscription service.
     * @return The context that exposes the target type, or `Optional.empty` if no known
     *   context does so.
     */
    @VisibleForTesting
    internal fun findContextOf(target: Target): Optional<BoundedContext> =
        types.find(target.type())

    @Suppress("TooManyFunctions") // Implements the abstract methods of `ServiceDelegate`.
    private class SubscriptionImpl(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : ServiceDelegate<Topic, Subscription>(service, types, application) {

        override fun enclosedMessageTypes(topic: Topic): ImmutableList<TypeName> = typesOf(topic)

        override fun tenantOf(topic: Topic): TenantId = topic.context.tenantId

        override fun idOf(topic: Topic): Message = topic.id

        override fun refusedRequest(topic: Topic): RefusedRequest =
            RefusedRequest.newBuilder()
                .setTopic(topic)
                .build()

        override fun tenantNotSpecified(topic: Topic): EventMessage =
            TopicTenantNotSpecified.newBuilder()
                .setId(topic.id)
                .setActorContext(topic.context)
                .build()

        override fun tenantNotExpected(topic: Topic, tenant: TenantId): EventMessage =
            TopicTenantNotExpected.newBuilder()
                .setId(topic.id)
                .setActorContext(topic.context)
                .setTenant(tenant)
                .build()

        /**
         * Creates a subscription in the Bounded Context that serves all the targets of
         * the topic.
         *
         * A topic is served by one context only if all its targets are of entity types,
         * and that context serves them all.
         */
        override fun serve(
            context: BoundedContext,
            topic: Topic,
            observer: StreamObserver<Subscription>,
            params: Any?
        ) {
            if (!validated(topic, context, observer)) {
                return
            }
            val holders: SortedMap<BoundedContext, Set<Int>> =
                sortedMapOf(context to allTargetsOf(topic))
            subscribeIn(holders, topic, observer)
        }

        /**
         * Creates a subscription in the Bounded Contexts that serve the targets of the topic.
         *
         * A target of an entity type is served by the context that serves the type.
         * A topic with a target of an entity type that no context serves is
         * [refused][refuseNotServed]. A target of an event type is served by each Bounded
         * Context of the application whose tenancy fits the topic. If no context fits,
         * the topic is [refused][refuseMisfit] with
         * [TENANT_ERROR][io.spine.core.ErrorCase.TENANT_ERROR].
         *
         * The tenant of the topic must fit each context that serves the entity type of
         * a target. If the topic has a target of an event type, or a type that no context
         * serves, a topic with a tenant is also refused unless the tenant is registered in
         * the application.
         *
         * The tenant is checked by the contexts that serve the entity types first. So if
         * the topic also has a target of an event type, and its tenancy fits no context,
         * the context that serves the entity type of a target records the refusal. The first
         * context of the application records it only if no context serves the entity type of
         * a target.
         *
         * A topic that violates the constraints of its Protobuf type, for example, one
         * without an ID, is refused with
         * [INVALID_REQUEST][io.spine.core.ErrorCase.INVALID_REQUEST]. The constraints are
         * checked after the tenancy, so a topic that the tenancy checks above refuse gets
         * `TENANT_ERROR`, even if it also violates the constraints.
         */
        @Suppress("ReturnCount") // Each check answers the client when it refuses the topic.
        override fun serveNoContext(
            topic: Topic,
            observer: StreamObserver<Subscription>,
            params: Any?
        ) {
            val routing = TopicRouting(topic) { find(it) }
            val admitted = routing.servingContexts().all { admitted(it, topic, observer) }
            if (!admitted) {
                return
            }
            var fitting = ImmutableSortedSet.of<BoundedContext>()
            if (routing.hasEvents()) {
                fitting = fittingContexts(topic)
                if (fitting.isEmpty()) {
                    refuseMisfit(topic, observer)
                    return
                }
            }
            if (routing.anyNotServedByOne() && !admittedToAll(topic, observer)) {
                return
            }
            if (!validated(topic, routing.firstServingContext(), observer)) {
                return
            }
            val unservedEntity = routing.unservedEntity
            if (unservedEntity != null) {
                refuseNotServed(topic, unservedEntity, observer)
                return
            }
            subscribeIn(routing.holders(fitting), topic, observer)
        }

        /**
         * Checks that the topic satisfies its constraints.
         *
         * Rejects the topic that does not, recording the violations in the given
         * Bounded Context, or in the log of the application if there is no such context.
         *
         * @return `true` if the topic is valid.
         */
        private fun validated(
            topic: Topic,
            recorder: BoundedContext?,
            observer: StreamObserver<Subscription>
        ): Boolean {
            val violations = Validate.violationsOf(topic)
            if (violations.isEmpty()) {
                return true
            }
            if (recorder == null) {
                refuse(topic, INVALID_REQUEST, observer, ViolationText.ofAll(violations))
            } else {
                val error = ValidationError.newBuilder()
                    .addAllConstraintViolation(violations)
                    .build()
                val failed = TopicValidationFailed.newBuilder()
                    .setId(topic.id)
                    .setValidationError(error)
                    .setActorContext(topic.context)
                    .build()
                reject(recorder, topic, failed, INVALID_REQUEST, observer)
            }
            return false
        }

        /**
         * Creates the subscription to the topic, and registers it in each of the given
         * Bounded Contexts for the given targets.
         *
         * The subscription is registered only if each context allows subscribing to its
         * targets. Otherwise, the first context that does not records the refusal.
         * If a context fails to register the subscription, the contexts that did
         * register it drop it.
         *
         * @param holders The contexts to register the subscription in, with the indexes of
         *   the targets that each of them serves.
         */
        @Suppress(
            "TooGenericExceptionCaught", // Any failure must drop the registered subscription.
            "ReturnCount" // Each check answers the client when it refuses the topic.
        )
        private fun subscribeIn(
            holders: SortedMap<BoundedContext, Set<Int>>,
            topic: Topic,
            observer: StreamObserver<Subscription>
        ) {
            for ((context, targets) in holders) {
                val stand = context.stand()
                val unsupported = targets.map { topic.getTarget(it) }
                    .firstOrNull { !stand.allowsSubscriptionTo(it) }
                if (unsupported != null) {
                    val event = UnsupportedTopicReceived.newBuilder()
                        .setId(topic.id)
                        .setTypeName(unsupported.type().value())
                        .setActorContext(topic.context)
                        .build()
                    reject(context, topic, event, UNSUPPORTED_REQUEST, observer)
                    return
                }
            }
            val subscription = Subscriptions.from(topic)
            val registered = mutableListOf<BoundedContext>()
            for ((context, targets) in holders) {
                try {
                    context.stand()
                        .subscribe(subscription, targets, readSideFiltersFor(context))
                } catch (e: RuntimeException) {
                    cancelIn(registered, subscription, this)
                    fail(context, topic, e, observer)
                    return
                }
                registered.add(context)
            }
            observer.onNext(subscription)
            observer.onCompleted()
        }

        override fun failureEvent(topic: Topic, error: Error): EventMessage =
            SubscriptionServiceFailed.newBuilder()
                .setTopic(topic.id)
                .setError(error)
                .setActorContext(topic.context)
                .build()
    }

    /**
     * An abstract base for the delegates that serve requests for an existing subscription.
     */
    @Suppress("TooManyFunctions") // Implements the abstract methods of `ServiceDelegate`.
    private abstract class SubscriptionDelegate(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : ServiceDelegate<Subscription, Response>(service, types, application) {

        override fun enclosedMessageTypes(subscription: Subscription): ImmutableList<TypeName> =
            typesOf(subscription.topic)

        override fun tenantOf(subscription: Subscription): TenantId =
            subscription.topic.context.tenantId

        override fun idOf(subscription: Subscription): Message = subscription.id

        override fun tenantNotSpecified(subscription: Subscription): EventMessage =
            SubscriptionTenantNotSpecified.newBuilder()
                .setId(subscription.id)
                .setActorContext(actorOf(subscription))
                .build()

        override fun tenantNotExpected(
            subscription: Subscription,
            tenant: TenantId
        ): EventMessage =
            SubscriptionTenantNotExpected.newBuilder()
                .setId(subscription.id)
                .setActorContext(actorOf(subscription))
                .setTenant(tenant)
                .build()

        /**
         * Serves the request in the Bounded Contexts that have the subscription.
         *
         * The given context serves the types of all the topic targets, and has admitted
         * the tenant of the subscription. The topic in the request does not decide where
         * the request is served, though: a client may send the subscription back with
         * a modified topic. So, like [serveNoContext], this method finds the contexts that
         * have the subscription by its ID.
         */
        final override fun serve(
            context: BoundedContext,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            serveHolders(subscription, ImmutableSortedSet.of(context), observer, params)
        }

        /**
         * Serves the request in those Bounded Contexts of the application that have
         * the subscription.
         *
         * The topic has a target of an event type, or the entity types of its targets are
         * served by different Bounded Contexts, or some of them by none. Upon subscribing, the
         * subscription [was created][SubscriptionImpl.serveNoContext] in each context that
         * serves an entity type of a target and, for the targets of event types, in each
         * context whose tenancy fits the topic. The contexts may still differ in which of them
         * hold the subscription, for example, when a subscription is created in one
         * context directly.
         *
         * The request is refused with [TENANT_ERROR][io.spine.core.ErrorCase.TENANT_ERROR]
         * if its tenant does not fit a context that serves the entity type of a target, or if
         * it has a target of an event type and its tenancy fits no context. If the topic has
         * a target of an event type, or of a type that no context serves, a subscription
         * whose topic has a tenant is also refused unless the tenant is registered in
         * the application.
         *
         * The tenant is checked by the contexts that serve the entity types first. So if
         * the topic also has a target of an event type, and its tenancy fits no context,
         * the context that serves the entity type of a target records the refusal. The first
         * context of the application records it only if no context serves the entity type of
         * a target.
         *
         * A subscription that violates the constraints of its Protobuf type, for example,
         * one without an ID, is refused with
         * [INVALID_REQUEST][io.spine.core.ErrorCase.INVALID_REQUEST]. The constraints are
         * checked after the tenancy, so a subscription that the tenancy checks above refuse
         * gets `TENANT_ERROR`, even if it also violates the constraints.
         *
         * If no context has the subscription, the request is refused with
         * [UNSUPPORTED_REQUEST][io.spine.core.ErrorCase.UNSUPPORTED_REQUEST]. A context
         * that serves an entity type of a target records the request. If there is no such
         * context, the request is [refused][refuseNotServed] without recording it in
         * a context.
         *
         * The original `observer` is only fed with an acknowledgement once after the request
         * is served in each Bounded Context. This is because it is not possible to call
         * `onCompleted()` several times, which would happen should we pass the original
         * `observer` to each Bounded Context.
         */
        @Suppress("ReturnCount") // Each check answers the client when it refuses the request.
        final override fun serveNoContext(
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            val routing = TopicRouting(subscription.topic) { find(it) }
            val served = routing.servingContexts()
            val admitted = served.all { admitted(it, subscription, observer) }
            if (!admitted) {
                return
            }
            if (routing.hasEvents() && fittingContexts(subscription).isEmpty()) {
                refuseMisfit(subscription, observer)
                return
            }
            if (routing.anyNotServedByOne() && !admittedToAll(subscription, observer)) {
                return
            }
            serveHolders(subscription, served, observer, params)
        }

        /**
         * Serves the request in the Bounded Contexts that have the subscription, finding them
         * by the ID of the subscription.
         *
         * @param served The contexts that serve the entity types of the topic targets, which
         *   have admitted the tenant of the subscription; they record the problems with
         *   the request.
         */
        @Suppress("ReturnCount") // Each check answers the client when it refuses the request.
        private fun serveHolders(
            subscription: Subscription,
            served: SortedSet<BoundedContext>,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            if (!validated(subscription, served, observer)) {
                return
            }
            val holders = ImmutableSortedSet.copyOf(
                contexts().filter { it.stand().hasSubscription(subscription) }
            )
            if (holders.isEmpty() && served.isEmpty()) {
                refuseNotServed(subscription, observer)
                return
            }
            val missing = served.firstOrNull { it !in holders }
            if (missing != null && (holders.isEmpty() || servesOnlyComplete())) {
                val unknown = unknownSubscriptionEvent(subscription)
                reject(missing, subscription, unknown, UNSUPPORTED_REQUEST, observer)
                return
            }
            serveIn(holders, subscription, observer, params)
        }

        /**
         * Checks that the subscription satisfies its constraints.
         *
         * Rejects the subscription that does not, recording the violations in the first of
         * the given Bounded Contexts, or in the log of the application if there are none.
         *
         * @return `true` if the subscription is valid.
         */
        private fun validated(
            subscription: Subscription,
            served: SortedSet<BoundedContext>,
            observer: StreamObserver<Response>
        ): Boolean {
            val violations = Validate.violationsOf(subscription)
            if (violations.isEmpty()) {
                return true
            }
            if (served.isEmpty()) {
                refuse(subscription, INVALID_REQUEST, observer, ViolationText.ofAll(violations))
            } else {
                val error = ValidationError.newBuilder()
                    .addAllConstraintViolation(violations)
                    .build()
                val failed = SubscriptionValidationFailed.newBuilder()
                    .setId(subscription.id)
                    .setValidationError(error)
                    .setActorContext(actorOf(subscription))
                    .build()
                reject(served.first(), subscription, failed, INVALID_REQUEST, observer)
            }
            return false
        }

        /**
         * Tells whether the request is served only if each context that serves an entity type
         * of the topic targets has the subscription.
         */
        protected abstract fun servesOnlyComplete(): Boolean

        /**
         * Serves the request in the given Bounded Contexts, which have the subscription.
         */
        protected abstract fun serveIn(
            holders: ImmutableSortedSet<BoundedContext>,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        )

        /**
         * Serves the request with the given `Stand`.
         */
        protected abstract fun serveBy(
            stand: Stand,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        )

        /**
         * Creates the event that records a request for a subscription that
         * the bounded context does not have.
         */
        protected abstract fun unknownSubscriptionEvent(subscription: Subscription): EventMessage

        override fun failureEvent(subscription: Subscription, error: Error): EventMessage =
            SubscriptionServiceFailed.newBuilder()
                .setTopic(subscription.topic.id)
                .setSubscription(subscription.id)
                .setError(error)
                .setActorContext(actorOf(subscription))
                .build()
    }

    private class ActivationImpl(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : SubscriptionDelegate(service, types, application) {

        override fun refusedRequest(subscription: Subscription): RefusedRequest =
            RefusedRequest.newBuilder()
                .setSubscriptionActivation(subscription)
                .build()

        override fun serveBy(
            stand: Stand,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            val callback = params as SubscriptionCallback
            stand.activate(subscription, callback, observer)
        }

        /**
         * Returns `true`: a subscription activated in some of the contexts that serve
         * the entity types of its targets would miss the updates of the other targets.
         */
        override fun servesOnlyComplete(): Boolean = true

        /**
         * Activates the subscription in each of the given Bounded Contexts, and then
         * [confirms][ActivationConfirmation.send] the activation to the client.
         *
         * The updates that come before that are [held][HoldingCallback] until the confirmation.
         *
         * A context loses the subscription while it is activated if a concurrent request
         * cancels it. The activation then ends as the cancellation does: the contexts that
         * activated the subscription release it, and the stream completes.
         *
         * If a context fails to activate the subscription otherwise, or the held updates cannot
         * be sent, the failure closes the stream, and then the subscription is cancelled in all
         * the contexts, so that no context keeps serving it. The failure comes first, because
         * the cancellation would complete the stream.
         */
        @Suppress("TooGenericExceptionCaught") // Any failure must cancel the subscription.
        override fun serveIn(
            holders: ImmutableSortedSet<BoundedContext>,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            val gatheringObserver = StreamObservers.memoizingObserver<Response>()
            val callback = params as HoldingCallback
            var current = holders.first()
            try {
                for (context in holders) {
                    current = context
                    serveBy(context.stand(), subscription, gatheringObserver, callback)
                }
                ActivationConfirmation.send()
                callback.release()
            } catch (ignored: UnsupportedRequestException) {
                endCancelled(subscription, callback)
                return
            } catch (e: RuntimeException) {
                try {
                    fail(current, subscription, e, observer)
                } finally {
                    cancelIn(holders, subscription, this)
                }
                return
            }
            observer.onNext(gatheringObserver.firstResponse())
            observer.onCompleted()
        }

        /**
         * Ends the activation of a subscription that a concurrent request cancels.
         *
         * Releases the subscription in the contexts that activated it with the given
         * callback already, and completes the stream of updates.
         */
        private fun endCancelled(subscription: Subscription, callback: SubscriptionCallback) {
            atDebug.log {
                "The subscription `${subscription.id.value}` is cancelled while it is activated."
            }
            release(subscription, callback)
            callback.onCancelled()
        }

        /**
         * Cancels the subscription in the Bounded Contexts where the given callback serves it.
         *
         * Reacts to the cancellation of the gRPC call that activated the subscription.
         * Unlike a cancellation request, it is not refused for the contexts that do not have
         * the subscription, and posts no event about them: the subscription may already be
         * cancelled, or activated again by another call.
         *
         * A failure to cancel is logged, and does not stop cancelling the subscription in
         * other contexts.
         */
        @Suppress("TooGenericExceptionCaught") // A failure in one context must not stop others.
        fun release(subscription: Subscription, callback: SubscriptionCallback) {
            for (context in contexts()) {
                try {
                    if (context.stand().release(subscription, callback)) {
                        atDebug.log {
                            "The call that activated the subscription" +
                                    " `${subscription.id.value}` is cancelled." +
                                    " The subscription is cancelled in the bounded context" +
                                    " `${context.name().value}`."
                        }
                    }
                } catch (e: RuntimeException) {
                    atError.withCause(e).log {
                        "Unable to cancel the subscription `${subscription.id.value}`" +
                                " in the bounded context `${context.name().value}`" +
                                " after the call that activated it is cancelled."
                    }
                }
            }
        }

        override fun unknownSubscriptionEvent(subscription: Subscription): EventMessage =
            UnknownSubscriptionActivationRequested.newBuilder()
                .setId(subscription.id)
                .setActorContext(actorOf(subscription))
                .build()
    }

    private class CancellationImpl(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : SubscriptionDelegate(service, types, application) {

        override fun refusedRequest(subscription: Subscription): RefusedRequest =
            RefusedRequest.newBuilder()
                .setSubscriptionCancellation(subscription)
                .build()

        override fun serveBy(
            stand: Stand,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            stand.cancel(subscription, observer)
        }

        /**
         * Returns `false`: a cancellation that failed in some contexts may be requested
         * again, and then only the contexts that still have the subscription serve it.
         */
        override fun servesOnlyComplete(): Boolean = false

        /**
         * Cancels the subscription in each of the given Bounded Contexts.
         *
         * A context that loses the subscription meanwhile, because a concurrent request
         * cancels it, is skipped: the subscription is cancelled there anyway.
         *
         * A failure in one context does not stop cancelling the subscription in the others.
         * The first failure is answered and recorded after that.
         */
        @Suppress("TooGenericExceptionCaught") // A failure in one context must not stop others.
        override fun serveIn(
            holders: ImmutableSortedSet<BoundedContext>,
            subscription: Subscription,
            observer: StreamObserver<Response>,
            params: Any?
        ) {
            var failure: Pair<BoundedContext, RuntimeException>? = null
            for (context in holders) {
                try {
                    serveBy(context.stand(), subscription, noOpObserver(), params)
                } catch (ignored: UnsupportedRequestException) {
                    atDebug.log {
                        "Skipped the bounded context `${context.name().value}`," +
                                " which lost the subscription `${subscription.id.value}`."
                    }
                } catch (e: RuntimeException) {
                    if (failure == null) {
                        failure = context to e
                    }
                }
            }
            val first = failure
            if (first != null) {
                val (context, error) = first
                fail(context, subscription, error, observer)
                return
            }
            observer.onNext(ok())
            observer.onCompleted()
        }

        override fun unknownSubscriptionEvent(subscription: Subscription): EventMessage =
            UnknownSubscriptionCancellationRequested.newBuilder()
                .setId(subscription.id)
                .setActorContext(actorOf(subscription))
                .build()
    }

    /**
     * The Bounded Contexts that serve the targets of a topic.
     *
     * A target of an entity type is served by the context that serves the type. A target of
     * an event type is served by every context whose tenancy fits the topic.
     *
     * @param topic The topic whose target types are known to the server.
     * @param find The function that finds the context serving an entity type.
     */
    private class TopicRouting(topic: Topic, find: (TypeName) -> Optional<BoundedContext>) {

        /**
         * The contexts that serve the entity types of targets, with the indexes of
         * those targets.
         */
        private val served = TreeMap<BoundedContext, MutableSet<Int>>()

        /**
         * The indexes of the targets of event types.
         */
        private val events = mutableListOf<Int>()

        /**
         * The first entity type of a target that no context serves, if any.
         */
        var unservedEntity: TypeName? = null
            private set

        /**
         * Tells if the topic has no targets.
         */
        private val noTargets: Boolean

        init {
            val types = typesOf(topic)
            noTargets = types.isEmpty()
            types.forEachIndexed { index, type ->
                if (topic.getTarget(index).ofEvent()) {
                    events.add(index)
                } else {
                    val context = find(type).getOrNull()
                    if (context != null) {
                        served.getOrPut(context) { TreeSet() }.add(index)
                    } else if (unservedEntity == null) {
                        unservedEntity = type
                    }
                }
            }
        }

        /**
         * Obtains the contexts that serve the entity types of targets, in their
         * natural order.
         */
        fun servingContexts(): ImmutableSortedSet<BoundedContext> =
            ImmutableSortedSet.copyOf(served.keys)

        /**
         * Obtains the first of the contexts that serve the entity types of targets,
         * or `null` if no context serves such a type.
         */
        fun firstServingContext(): BoundedContext? =
            if (served.isEmpty()) null else served.firstKey()

        /**
         * Tells if the topic has a target of an event type.
         */
        fun hasEvents(): Boolean = events.isNotEmpty()

        /**
         * Tells if the topic has no targets, or a target that no single context serves:
         * a target of an event type, or of an entity type that no context serves.
         */
        fun anyNotServedByOne(): Boolean = noTargets || unservedEntity != null || hasEvents()

        /**
         * Obtains the contexts that hold the subscription, with the indexes of
         * the targets that each of them serves.
         *
         * @param fitting The contexts whose tenancy fits the topic, which serve the targets of
         *   event types.
         */
        fun holders(fitting: Iterable<BoundedContext>): SortedMap<BoundedContext, Set<Int>> {
            val result = TreeMap<BoundedContext, Set<Int>>()
            served.forEach { (context, targets) -> result[context] = targets.toSortedSet() }
            if (hasEvents()) {
                fitting.forEach { context ->
                    result[context] = (result[context].orEmpty() + events).toSortedSet()
                }
            }
            return result
        }
    }

    public companion object {

        /**
         * Creates the service that serves the subscriptions with the Bounded Contexts
         * of the given application.
         */
        @JvmStatic
        public fun of(application: Application): SubscriptionService {
            val dictionary = TypeDictionary.newBuilder()
            application.contexts().forEach { context ->
                dictionary.putAll(context) { it.stand().exposedTypes() }
            }
            return SubscriptionService(dictionary.build(), application)
        }
    }
}

/**
 * Obtains the actor context of the topic of the given subscription.
 */
private fun actorOf(subscription: Subscription): ActorContext = subscription.topic.context

/**
 * Obtains the types of the targets of the topic, in the order of the targets.
 */
private fun typesOf(topic: Topic): ImmutableList<TypeName> =
    ImmutableList.copyOf(topic.targetList.map { it.type() })

/**
 * Obtains the indexes of all the targets of the topic.
 */
private fun allTargetsOf(topic: Topic): Set<Int> = ImmutableSet.copyOf(0..<topic.targetCount)

/**
 * Cancels the subscription in the given Bounded Contexts.
 *
 * A failure to cancel is logged, and does not stop cancelling the subscription in
 * other contexts.
 */
@Suppress("TooGenericExceptionCaught") // A failure in one context must not stop others.
private fun cancelIn(
    contexts: Iterable<BoundedContext>,
    subscription: Subscription,
    logging: WithLogging
) {
    for (context in contexts) {
        try {
            context.stand()
                .cancel(subscription, noOpObserver())
        } catch (e: RuntimeException) {
            logging.atError.withCause(e).log {
                "Unable to cancel the subscription `${subscription.id.value}`" +
                        " in the bounded context `${context.name().value}`."
            }
        }
    }
}
