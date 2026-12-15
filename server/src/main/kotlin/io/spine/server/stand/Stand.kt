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

package io.spine.server.stand

import com.google.common.collect.ImmutableSet
import com.google.errorprone.annotations.CanIgnoreReturnValue
import io.grpc.stub.StreamObserver
import io.spine.annotation.VisibleForTesting
import io.spine.base.EntityState
import io.spine.client.AppQuery
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.client.Subscription
import io.spine.client.Target
import io.spine.core.Origin
import io.spine.core.Response
import io.spine.core.Responses
import io.spine.grpc.StreamObservers.ack
import io.spine.server.Closeable
import io.spine.server.Identity
import io.spine.server.bus.Listener
import io.spine.server.entity.Entity
import io.spine.server.entity.EntityLifecycle
import io.spine.server.entity.EntityRecordChange
import io.spine.server.entity.Repository
import io.spine.server.entity.StorageConverter
import io.spine.server.tenant.QueryOperation
import io.spine.server.tenant.SubscriptionOperation
import io.spine.server.tenant.TenantAwareOperation
import io.spine.server.tenant.TenantAwareRunner
import io.spine.server.type.EventEnvelope
import io.spine.server.type.toTypeUrl
import io.spine.type.TypeName
import io.spine.type.TypeUrl
import kotlin.jvm.optionals.getOrNull

/**
 * A bridge that connects [QueryService][io.spine.server.QueryService] and
 * [SubscriptionService][io.spine.server.SubscriptionService] with a Read-side of
 * a Bounded Context.
 *
 * Each [BoundedContext][io.spine.server.BoundedContext] contains only one
 * instance of `Stand`.
 *
 * The `Stand` is responsible for obtaining results of [queries][execute] sent by
 * the [QueryService][io.spine.server.QueryService].
 *
 * The `Stand` also manages [registration of subscriptions][subscribe], their
 * [activation][activate], and delivering updates to the subscribers when requested by
 * the [SubscriptionService][io.spine.server.SubscriptionService].
 *
 * See the [Spine Architecture Diagram](https://spine.io/docs/introduction/diagrams/spine-architecture-diagram-full-screen/).
 */
@Suppress("TooManyFunctions") // Serves both queries and subscriptions of a context.
public class Stand private constructor(

    /**
     * Tells if this `Stand` serves a multi-tenant Bounded Context.
     */
    @get:VisibleForTesting
    internal val isMultiTenant: Boolean,

    /**
     * Manages the entity [types][TypeUrl] exposed via this instance of `Stand`.
     */
    private val typeRegistry: TypeRegistry,

    /**
     * Manages the subscriptions for this instance of `Stand`.
     *
     * The registry is shared between a domain Bounded Context and its system counterpart.
     */
    private val subscriptionRegistry: SubscriptionRegistry,

    /**
     * The read-side filters of the context of this `Stand`.
     */
    private val readSideFilters: ReadSideFilters
) : Closeable {

    private val topicValidator = TopicValidator(typeRegistry)
    private val queryValidator = QueryValidator(typeRegistry, refuseInternal = true)

    /**
     * Validates the queries that come from inside the context of this `Stand`,
     * which may target internal entity states.
     */
    private val insideQueryValidator = QueryValidator(typeRegistry, refuseInternal = false)
    private val subscriptionValidator = SubscriptionValidator(subscriptionRegistry)
    private val eventTap = EventTap(subscriptionRegistry)

    /**
     * Test-only method that posts the state of an entity to this stand.
     *
     * The only purpose of this method is to deliver the new entity state to the
     * subscribers through the artificially created
     * [EntityStateChanged][io.spine.system.server.event.EntityStateChanged] event.
     * It doesn't do any proper lifecycle management, ignoring "archived"/"deleted" actions,
     * IDs of applied messages, etc.
     *
     * @param entity The entity whose state to post.
     * @param lifecycle The lifecycle of the entity.
     */
    @VisibleForTesting
    internal fun <I : Any, S : EntityState<I>> post(
        entity: Entity<I, S>,
        lifecycle: EntityLifecycle
    ) {
        val record = StorageConverter.toEntityRecord(entity)
            .build()
        val change = EntityRecordChange.newBuilder()
            .setNewValue(record)
            .build()
        val origin = Identity.byString("Stand-received-entity-update")
        lifecycle.onStateChanged(change, ImmutableSet.of(origin), Origin.getDefaultInstance())
    }

    /**
     * Registers the inactive subscription in this `Stand` for the given targets of
     * its topic.
     *
     * The given subscription may be shared between different Bounded Contexts. Each of
     * them holds the targets of the topic that it serves, so that an update of a target
     * comes from the context that serves the target.
     *
     * The updates of the subscription pass the [read-side filters][ReadSideFilter] of
     * the context of this `Stand` before they reach the subscriber.
     *
     * @param subscription An existing subscription.
     * @param targets The indexes of the topic targets to serve.
     * @throws InvalidRequestException If the topic fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not allow subscribing to one
     *   of the given targets.
     * @throws IllegalArgumentException If this `Stand` already has the subscription, or
     *   the targets are empty or out of the range of the topic targets.
     */
    public fun subscribe(subscription: Subscription, targets: Set<Int>) {
        subscribe(subscription, targets, ReadSideFilters.none())
    }

    /**
     * Registers the inactive subscription as the public [subscribe] does.
     *
     * The updates of the subscription also pass the given filters, after the filters of
     * the context of this `Stand`.
     *
     * @param subscription An existing subscription.
     * @param targets The indexes of the topic targets to serve.
     * @param outerFilters The filters to apply after the filters of the context.
     * @throws InvalidRequestException If the topic fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not allow subscribing to one
     *   of the given targets.
     * @throws IllegalArgumentException If this `Stand` already has the subscription, or
     *   the targets are empty or out of the range of the topic targets.
     * @see allowsSubscriptionTo
     */
    internal fun subscribe(
        subscription: Subscription,
        targets: Set<Int>,
        outerFilters: ReadSideFilters
    ) {
        val filters = readSideFilters.then(outerFilters)
        val topic = subscription.topic
        targets.forEach { topic.checkHasTarget(it) }
        topicValidator.validate(topic, targets)

        val tenantId = topic.context.tenantId
        val op = object : TenantAwareOperation(tenantId) {
            override fun run() {
                subscriptionRegistry.add(subscription, targets, filters)
            }
        }
        op.execute()
    }

    /**
     * Tells whether this `Stand` allows subscribing to the given target.
     *
     * A `Stand` allows subscribing to a target of an entity type that it exposes
     * for subscription, and to a target of any event type.
     */
    internal fun allowsSubscriptionTo(target: Target): Boolean = topicValidator.allows(target)

    /**
     * Activates the subscription registered via [subscribe] method.
     *
     * After the activation, the clients will start receiving the updates via the passed
     * `SubscriptionCallback`. If the subscription is already activated with another
     * callback, that callback receives no updates after that, and is
     * [told][SubscriptionCallback.onCancelled] about it.
     *
     * @param subscription The subscription to activate.
     * @param callback The action that notifies the subscribers about an update.
     * @param responseObserver An observer to notify of a successful acknowledgement of
     *   the subscription activation.
     * @throws InvalidRequestException If the subscription fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not have the subscription,
     *   including when the subscription is cancelled while it is activated.
     * @see subscribe
     */
    public fun activate(
        subscription: Subscription,
        callback: SubscriptionCallback,
        responseObserver: StreamObserver<Response>
    ) {
        subscriptionValidator.validate(subscription)
        val op = object : SubscriptionOperation(subscription) {
            override fun run() {
                if (!subscriptionRegistry.activate(subscription, callback)) {
                    throw UnsupportedRequestException(subscription, CANCELLED)
                }
                ack(responseObserver)
            }
        }
        op.execute()
    }

    /**
     * Cancels the [Subscription].
     *
     * Typically invoked to cancel the previous [activate] call.
     *
     * After this method is called, the subscribers stop receiving the updates,
     * related to the given `Subscription`. The callback with which the subscription is
     * activated is [told][SubscriptionCallback.onCancelled] about the cancellation.
     *
     * @param subscription The subscription to cancel.
     * @param responseObserver An observer to notify of a successful acknowledgement of
     *   the subscription cancellation.
     * @throws InvalidRequestException If the subscription fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not have the subscription.
     */
    public fun cancel(subscription: Subscription, responseObserver: StreamObserver<Response>) {
        subscriptionValidator.validate(subscription)

        val op = object : SubscriptionOperation(subscription) {
            override fun run() {
                subscriptionRegistry.remove(subscription)
                    .ifPresent { record ->
                        record.notifyCancelled()
                        ack(responseObserver)
                    }
            }
        }
        op.execute()
    }

    /**
     * Cancels the subscription if it is activated with the given callback.
     *
     * Handles a stream of updates that ends without a [cancellation][cancel], for example,
     * because its client is gone. A subscription that is not activated, or is activated
     * again with another callback, stays.
     *
     * The subscription is looked up among those of the tenant of its topic.
     *
     * @param subscription The subscription to cancel.
     * @param callback The callback with which the subscription must be activated.
     * @return `true` if this `Stand` had the subscription activated with the callback,
     *   and cancelled it.
     */
    internal fun release(subscription: Subscription, callback: SubscriptionCallback): Boolean {
        val tenantId = subscription.topic.context.tenantId
        return TenantAwareRunner.with(tenantId).evaluate {
            val released = subscriptionRegistry.removeIfActivatedWith(subscription, callback)
            released.ifPresent(SubscriptionRecord::release)
            released.isPresent
        }
    }

    /**
     * Obtains the bus listener that propagates all events and state updates to subscriptions.
     */
    public fun eventListener(): Listener<EventEnvelope> = eventTap

    /**
     * Reads all [Entity] types exposed for reading by this instance of `Stand`.
     *
     * In order to expose the type, use [registerTypeSupplier].
     *
     * The result includes all values from [exposedAggregateTypes] as well.
     *
     * @return The set of types as [TypeUrl] instances.
     */
    public fun exposedTypes(): ImmutableSet<TypeUrl> = typeRegistry.allTypes()

    /**
     * Reads all [Aggregate][io.spine.server.aggregate.Aggregate] entity types
     * exposed for reading by this instance of `Stand`.
     *
     * Use [registerTypeSupplier] to expose an `Aggregate` type.
     *
     * @return The set of types as [TypeUrl] instances.
     */
    public fun exposedAggregateTypes(): ImmutableSet<TypeUrl> = typeRegistry.aggregateTypes()

    /**
     * Reads a particular set of items from the read-side of the application and
     * feeds the result into an instance.
     *
     * [Query] defines the query target and the expected detail level for the response.
     *
     * The query results are fed to an instance of [StreamObserver]<[QueryResponse]>.
     *
     * Serves the queries that come through the client API. The entity states pass
     * the [read-side filters][ReadSideFilter] of the context of this `Stand`
     * before they reach the observer.
     *
     * @param query The instance of query.
     * @param responseObserver The observer to feed the query results to.
     * @throws InvalidRequestException If the query fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not expose the target type of
     *   the query.
     */
    public fun execute(query: Query, responseObserver: StreamObserver<QueryResponse>) {
        execute(query, responseObserver, outerFilters = ReadSideFilters.none(), enclosing = null)
    }

    /**
     * Reads the entity states as the public [execute] does.
     *
     * The states also pass the given filters, after the filters of the context of
     * this `Stand`.
     *
     * @param query The instance of query.
     * @param responseObserver The observer to feed the query results to.
     * @param outerFilters The filters to apply after the filters of the context.
     * @param enclosing The Application Query whose handler runs the query, or `null` if
     *   the query does not come from such a handler.
     * @throws InvalidRequestException If the query fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not expose the target type of
     *   the query.
     */
    internal fun execute(
        query: Query,
        responseObserver: StreamObserver<QueryResponse>,
        outerFilters: ReadSideFilters,
        enclosing: AppQuery?
    ) {
        queryValidator.validate(query)
        run(query, responseObserver, readSideFilters.then(outerFilters), enclosing)
    }

    /**
     * Reads the entity states requested by a query of an entity of the context of
     * this `Stand`, internal states included.
     *
     * The entity states pass the [read-side filters][ReadSideFilter] of
     * the context before they reach the observer, as the states that the public [execute]
     * reads do. So the entity gets what the actor of the query may see.
     *
     * @param query The instance of query.
     * @param responseObserver The observer to feed the query results to.
     * @throws InvalidRequestException If the query fails validation.
     * @throws UnsupportedRequestException If this `Stand` does not serve the target type of
     *   the query.
     */
    internal fun executeFromInside(query: Query, responseObserver: StreamObserver<QueryResponse>) {
        insideQueryValidator.validate(query)
        run(query, responseObserver, filters = readSideFilters, enclosing = null)
    }

    /**
     * Reads the entity states that the query asks for, passes them through the given
     * filters, and feeds the response to the observer.
     *
     * The filters learn about the given Application Query, if the query comes from
     * its handler.
     */
    private fun run(
        query: Query,
        responseObserver: StreamObserver<QueryResponse>,
        filters: ReadSideFilters,
        enclosing: AppQuery?
    ) {
        val queryProcessor = processorFor(query.targetType())
        val op = object : QueryOperation(query) {
            override fun run() {
                val readResult = queryProcessor.process(query)
                val response = QueryResponse.newBuilder()
                    .addAllMessage(readResult)
                    .setResponse(Responses.ok())
                    .build()
                responseObserver.onNext(filters.applyToStates(response, query, enclosing))
                responseObserver.onCompleted()
            }
        }
        op.execute()
    }

    /**
     * Registers the passed `Repository` as an entity type supplier.
     */
    public fun registerTypeSupplier(repository: Repository<*, *>) {
        typeRegistry.register(repository)
    }

    override fun isOpen(): Boolean = typeRegistry.isOpen

    /**
     * Closes the `Stand` performing necessary cleanups.
     */
    override fun close() {
        typeRegistry.close()
    }

    /**
     * Factory method that determines a proper [QueryProcessor] implementation
     * depending on the type of the incoming [Query.getTarget].
     *
     * As `Stand` accumulates the read-side updates from various repositories,
     * the `Query` processing varies a lot. The target type of the incoming `Query`
     * tells the `Stand` about the essence of the object queried. Thus making it possible
     * to pick a proper strategy for data fetch.
     *
     * @param type The target type of the `Query`.
     * @return Suitable implementation of `QueryProcessor`.
     */
    private fun processorFor(type: TypeName): QueryProcessor =
        typeRegistry.recordRepositoryOf(type.toTypeUrl())
            .getOrNull()
            ?.let { EntityQueryProcessor(it) }
            ?: NO_OP_PROCESSOR

    /**
     * Tells whether this `Stand` has the given subscription.
     *
     * The subscription is looked up among those of the tenant of its topic.
     */
    internal fun hasSubscription(subscription: Subscription): Boolean {
        val tenantId = subscription.topic.context.tenantId
        val id = subscription.id
        return TenantAwareRunner.with(tenantId)
            .evaluate { subscriptionRegistry.containsId(id) }
    }

    public companion object {

        /**
         * Used to return an empty result collection for [Query].
         */
        private val NO_OP_PROCESSOR: QueryProcessor = NoOpQueryProcessor()

        /**
         * The message of the exception about a subscription cancelled while it is activated.
         */
        private const val CANCELLED = "The subscription is cancelled."

        /**
         * Creates a new builder of `Stand`.
         */
        @JvmStatic
        public fun newBuilder(): Builder = Builder()
    }

    /**
     * The builder of [Stand].
     */
    public class Builder {

        /**
         * The multi-tenancy flag for the `Stand` to build.
         *
         * The value of this field should be equal to that of the corresponding
         * [BoundedContextBuilder][io.spine.server.BoundedContextBuilder] and is not
         * supposed to be [set directly][setMultiTenant].
         *
         * If set directly, the value would be matched to the multi-tenancy flag of the
         * aggregating `BoundedContext`.
         */
        private var multiTenant = false

        private val typeRegistry: TypeRegistry = InMemoryTypeRegistry.newInstance()

        private var subscriptionRegistry: SubscriptionRegistry? = null

        /**
         * The read-side filters of the context of the `Stand` to build.
         */
        private var readSideFilters = ReadSideFilters.none()

        /**
         * Sets whether the `Stand` to build serves a multi-tenant Bounded Context.
         */
        @CanIgnoreReturnValue
        internal fun setMultiTenant(multiTenant: Boolean): Builder = apply {
            this.multiTenant = multiTenant
        }

        /**
         * Sets the read-side filters of the context of the `Stand` to build.
         */
        @CanIgnoreReturnValue
        internal fun setReadSideFilters(filters: ReadSideFilters): Builder = apply {
            readSideFilters = filters
        }

        /**
         * Makes the `Stand` to build share the subscriptions of the given `Stand`.
         *
         * A system Bounded Context and its domain counterpart share the subscriptions.
         */
        @CanIgnoreReturnValue
        internal fun withSubscriptionRegistryFrom(other: Stand): Builder = apply {
            subscriptionRegistry = other.subscriptionRegistry
        }

        /**
         * Builds an instance of `Stand`.
         *
         * This method is supposed to be called internally when building the aggregating
         * `BoundedContext`.
         *
         * @return A new instance of `Stand`.
         */
        internal fun build(): Stand {
            val registry = subscriptionRegistry
                ?: MultiTenantSubscriptionRegistry.newInstance(multiTenant)
                    .also { subscriptionRegistry = it }
            return Stand(
                isMultiTenant = multiTenant,
                typeRegistry = typeRegistry,
                subscriptionRegistry = registry,
                readSideFilters = readSideFilters
            )
        }
    }
}
