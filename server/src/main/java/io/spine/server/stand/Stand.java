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

package io.spine.server.stand;

import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.grpc.stub.StreamObserver;
import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.client.AppQuery;
import io.spine.client.EntityStateWithVersion;
import io.spine.client.Query;
import io.spine.client.QueryResponse;
import io.spine.client.Subscription;
import io.spine.client.Target;
import io.spine.core.Origin;
import io.spine.core.Response;
import io.spine.core.Responses;
import io.spine.server.Closeable;
import io.spine.server.Identity;
import io.spine.server.bus.Listener;
import io.spine.server.entity.Entity;
import io.spine.server.entity.EntityLifecycle;
import io.spine.server.entity.EntityRecordChange;
import io.spine.server.entity.Repository;
import io.spine.server.entity.StorageConverter;
import io.spine.server.tenant.QueryOperation;
import io.spine.server.tenant.SubscriptionOperation;
import io.spine.server.tenant.TenantAwareOperation;
import io.spine.server.tenant.TenantAwareRunner;
import io.spine.server.type.EventEnvelope;
import io.spine.type.TypeUrl;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.grpc.StreamObservers.ack;
import static io.spine.server.stand.TopicTargets.checkHasTarget;

/**
 * A bridge that connects {@link io.spine.server.QueryService QueryService} and
 * {@link io.spine.server.SubscriptionService SubscriptionService} with a Read-side of
 * a Bounded Context.
 *
 * <p>Each {@link io.spine.server.BoundedContext BoundedContext} contains only one
 * instance of {@code Stand}.
 *
 * <p>The {@code Stand} is responsible for obtaining results of
 * {@linkplain #execute(Query, StreamObserver) queries} sent by
 * the {@link io.spine.server.QueryService QueryService}.
 *
 * <p>The {@code Stand} also manages {@linkplain #subscribe(Subscription, Set)
 * registration of subscriptions}, their
 * {@linkplain #activate(Subscription, SubscriptionCallback, StreamObserver) activation}, and
 * delivering updates to the subscribers when requested by
 * the {@linkplain io.spine.server.SubscriptionService SubscriptionService}.
 *
 * @see <a href="https://spine.io/docs/introduction/diagrams/spine-architecture-diagram-full-screen/">
 *     Spine Architecture Diagram</a>
 */
public class Stand implements Closeable {

    /**
     * Used to return an empty result collection for {@link Query}.
     */
    private static final QueryProcessor NO_OP_PROCESSOR = new NoOpQueryProcessor();

    /**
     * The message of the exception about a subscription cancelled while it is activated.
     */
    private static final String CANCELLED = "The subscription is cancelled.";

    /**
     * Manages the subscriptions for this instance of {@code Stand}.
     *
     * <p>The registry is shared between a domain Bounded Context and its system counterpart.
     */
    private final SubscriptionRegistry subscriptionRegistry;

    /**
     * Manages the entity {@linkplain TypeUrl types} exposed via this instance of {@code Stand}.
     */
    private final TypeRegistry typeRegistry;

    private final boolean multiTenant;

    private final TopicValidator topicValidator;
    private final QueryValidator queryValidator;

    /**
     * Validates the queries that come from inside the context of this {@code Stand},
     * which may target internal entity states.
     */
    private final QueryValidator insideQueryValidator;
    private final SubscriptionValidator subscriptionValidator;

    /**
     * The read-side filters of the context of this {@code Stand}.
     */
    private final ReadSideFilters readSideFilters;

    private final EventTap eventTap;

    private Stand(Builder builder) {
        super();
        this.multiTenant = builder.isMultiTenant();
        this.readSideFilters = builder.readSideFilters;
        this.subscriptionRegistry = builder.subscriptionRegistry();
        this.typeRegistry = builder.typeRegistry();
        this.topicValidator = builder.topicValidator();
        this.queryValidator = builder.queryValidator();
        this.insideQueryValidator = new QueryValidator(typeRegistry, /* refuseInternal = */ false);
        this.subscriptionValidator = builder.subscriptionValidator();
        this.eventTap = new EventTap(subscriptionRegistry);
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * Test-only method that posts the state of an entity to this stand.
     *
     * @param entity
     *         the entity whose state to post
     * @param lifecycle
     *         the lifecycle of the entity
     * @implNote The only purpose of this method is to deliver the new entity state to the
     *         subscribers through the artificially created
     *         {@link io.spine.system.server.event.EntityStateChanged EntityStateChanged} event.
     *         It doesn't do any proper lifecycle management, ignoring "archived"/"deleted" actions,
     *         IDs of applied messages, etc.
     */
    @VisibleForTesting
    void post(Entity<?, ?> entity, EntityLifecycle lifecycle) {
        var record = StorageConverter.toEntityRecord(entity)
                                     .build();
        var change = EntityRecordChange.newBuilder()
                .setNewValue(record)
                .build();
        var origin = Identity.byString("Stand-received-entity-update");
        lifecycle.onStateChanged(change,
                                 ImmutableSet.of(origin),
                                 Origin.getDefaultInstance());
    }

    @Internal
    @VisibleForTesting
    public boolean isMultiTenant() {
        return multiTenant;
    }

    /**
     * Registers the inactive subscription in this {@code Stand} for the given targets of
     * its topic.
     *
     * <p>The given subscription may be shared between different Bounded Contexts. Each of
     * them holds the targets of the topic that it serves, so that an update of a target
     * comes from the context that serves the target.
     *
     * <p>The updates of the subscription pass the {@linkplain ReadSideFilter read-side
     * filters} of the context of this {@code Stand} before they reach the subscriber.
     *
     * @param subscription
     *         an existing subscription
     * @param targets
     *         the indexes of the topic targets to serve
     * @throws InvalidRequestException
     *         if the topic fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not allow subscribing to one of the given targets
     * @throws IllegalArgumentException
     *         if this {@code Stand} already has the subscription, or the targets are empty
     *         or out of the range of the topic targets
     * @see #allowsSubscriptionTo(Target)
     */
    public void subscribe(Subscription subscription, Set<Integer> targets)
            throws InvalidRequestException, UnsupportedRequestException {
        subscribe(subscription, targets, ReadSideFilters.none());
    }

    /**
     * Registers the inactive subscription as {@link #subscribe(Subscription, Set)} does.
     *
     * <p>The updates of the subscription also pass the given filters, after the filters of
     * the context of this {@code Stand}.
     *
     * @param subscription
     *         an existing subscription
     * @param targets
     *         the indexes of the topic targets to serve
     * @param outerFilters
     *         the filters to apply after the filters of the context
     * @throws InvalidRequestException
     *         if the topic fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not allow subscribing to one of the given targets
     * @throws IllegalArgumentException
     *         if this {@code Stand} already has the subscription, or the targets are empty
     *         or out of the range of the topic targets
     */
    @Internal
    public void subscribe(Subscription subscription,
                          Set<Integer> targets,
                          ReadSideFilters outerFilters)
            throws InvalidRequestException, UnsupportedRequestException {
        checkNotNull(subscription);
        checkNotNull(targets);
        checkNotNull(outerFilters);
        var filters = readSideFilters.then(outerFilters);
        var topic = subscription.getTopic();
        for (int index : targets) {
            checkHasTarget(topic, index);
        }
        topicValidator.validate(topic, targets);

        var tenantId = topic.getContext()
                            .getTenantId();
        var op = new TenantAwareOperation(tenantId) {
            @Override
            public void run() {
                subscriptionRegistry.add(subscription, targets, filters);
            }
        };
        op.execute();
    }

    /**
     * Tells whether this {@code Stand} allows subscribing to the given target.
     *
     * <p>A {@code Stand} allows subscribing to a target of an entity type that it exposes
     * for subscription, and to a target of any event type.
     */
    @Internal
    public boolean allowsSubscriptionTo(Target target) {
        checkNotNull(target);
        return topicValidator.allows(target);
    }

    /**
     * Activates the subscription registered via {@link #subscribe(Subscription, Set)
     * subscribe()} method.
     *
     * <p>After the activation, the clients will start receiving the updates via the passed
     * {@code SubscriptionCallback}. If the subscription is already activated with another
     * callback, that callback receives no updates after that, and is
     * {@linkplain SubscriptionCallback#onCancelled() told} about it.
     *
     * @param subscription
     *         the subscription to activate
     * @param callback
     *         the action that notifies the subscribers about an update
     * @param responseObserver
     *         an observer to notify of a successful acknowledgement of the subscription activation
     * @throws InvalidRequestException
     *         if the subscription fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not have the subscription, including when
     *         the subscription is cancelled while it is activated
     * @see #subscribe(Subscription, Set)
     */
    public void activate(Subscription subscription,
                         SubscriptionCallback callback,
                         StreamObserver<Response> responseObserver)
            throws InvalidRequestException, UnsupportedRequestException {
        checkNotNull(subscription);
        checkNotNull(callback);

        subscriptionValidator.validate(subscription);
        var op = new SubscriptionOperation(subscription) {
            @Override
            public void run() {
                if (!subscriptionRegistry.activate(subscription, callback)) {
                    throw new UnsupportedRequestException(subscription, CANCELLED);
                }
                ack(responseObserver);
            }
        };
        op.execute();
    }

    /**
     * Cancels the {@link Subscription}.
     *
     * <p>Typically invoked to cancel the previous
     * {@link #activate(Subscription, SubscriptionCallback, StreamObserver) activate()} call.
     *
     * <p>After this method is called, the subscribers stop receiving the updates,
     * related to the given {@code Subscription}. The callback with which the subscription is
     * activated is {@linkplain SubscriptionCallback#onCancelled() told} about the cancellation.
     *
     * @param subscription
     *         the subscription to cancel
     * @param responseObserver
     *         an observer to notify of a successful acknowledgement of the subscription
     *         cancellation.
     * @throws InvalidRequestException
     *         if the subscription fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not have the subscription
     */
    public void cancel(Subscription subscription, StreamObserver<Response> responseObserver)
            throws InvalidRequestException, UnsupportedRequestException {
        subscriptionValidator.validate(subscription);

        var op = new SubscriptionOperation(subscription) {
            @Override
            public void run() {
                subscriptionRegistry.remove(subscription)
                                    .ifPresent(record -> {
                                        record.notifyCancelled();
                                        ack(responseObserver);
                                    });
            }
        };
        op.execute();
    }

    /**
     * Cancels the subscription if it is activated with the given callback.
     *
     * <p>Handles a stream of updates that ends without a
     * {@linkplain #cancel(Subscription, StreamObserver) cancellation}, for example, because
     * its client is gone. A subscription that is not activated, or is activated again with
     * another callback, stays.
     *
     * <p>The subscription is looked up among those of the tenant of its topic.
     *
     * @param subscription
     *         the subscription to cancel
     * @param callback
     *         the callback with which the subscription must be activated
     * @return {@code true} if this {@code Stand} had the subscription activated with
     *         the callback, and cancelled it
     */
    @Internal
    public boolean release(Subscription subscription, SubscriptionCallback callback) {
        checkNotNull(subscription);
        checkNotNull(callback);
        var tenantId = subscription.getTopic()
                                   .getContext()
                                   .getTenantId();
        return TenantAwareRunner.with(tenantId).evaluate(() -> {
            var released = subscriptionRegistry.removeIfActivatedWith(subscription, callback);
            released.ifPresent(SubscriptionRecord::release);
            return released.isPresent();
        });
    }

    /**
     * Obtains the bus listener that propagates all events and state updates to subscriptions.
     */
    public Listener<EventEnvelope> eventListener() {
        return eventTap;
    }

    /**
     * Reads all {@link Entity} types exposed for reading by this instance of {@code Stand}.
     *
     * <p>In order to expose the type, use {@link Stand#registerTypeSupplier(Repository)}.
     *
     * <p>The result includes all values from {@link #exposedAggregateTypes()} as well.
     *
     * @return the set of types as {@link TypeUrl} instances
     */
    public ImmutableSet<TypeUrl> exposedTypes() {
        return typeRegistry.allTypes();
    }

    /**
     * Reads all {@link io.spine.server.aggregate.Aggregate Aggregate} entity types
     * exposed for reading by this instance of {@code Stand}.
     *
     * <p>Use {@link Stand#registerTypeSupplier(Repository)} to expose an {@code Aggregate} type.
     *
     * @return the set of types as {@link TypeUrl} instances
     */
    public ImmutableSet<TypeUrl> exposedAggregateTypes() {
        return typeRegistry.aggregateTypes();
    }

    /**
     * Reads a particular set of items from the read-side of the application and
     * feeds the result into an instance.
     *
     * <p>{@link Query} defines the query target and the expected detail level for the response.
     *
     * <p>The query results are fed to an instance
     * of {@link StreamObserver}&lt;{@link QueryResponse}&gt;.
     *
     * <p>Serves the queries that come through the client API. The entity states pass
     * the {@linkplain ReadSideFilter read-side filters} of the context of this {@code Stand}
     * before they reach the observer.
     *
     * @param query
     *         the instance of query
     * @param responseObserver
     *         the observer to feed the query results to
     * @throws InvalidRequestException
     *         if the query fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not expose the target type of the query
     */
    public void execute(Query query, StreamObserver<QueryResponse> responseObserver)
            throws InvalidRequestException, UnsupportedRequestException {
        execute(query, responseObserver, ReadSideFilters.none(), null);
    }

    /**
     * Reads the entity states as {@link #execute(Query, StreamObserver)} does.
     *
     * <p>The states also pass the given filters, after the filters of the context of
     * this {@code Stand}.
     *
     * @param query
     *         the instance of query
     * @param responseObserver
     *         the observer to feed the query results to
     * @param outerFilters
     *         the filters to apply after the filters of the context
     * @param enclosing
     *         the Application Query whose handler runs the query, or {@code null} if
     *         the query does not come from such a handler
     * @throws InvalidRequestException
     *         if the query fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not expose the target type of the query
     */
    @Internal
    public void execute(Query query,
                        StreamObserver<QueryResponse> responseObserver,
                        ReadSideFilters outerFilters,
                        @Nullable AppQuery enclosing)
            throws InvalidRequestException, UnsupportedRequestException {
        checkNotNull(outerFilters);
        queryValidator.validate(query);
        run(query, responseObserver, readSideFilters.then(outerFilters), enclosing);
    }

    /**
     * Reads the entity states requested by a query of an entity of the context of
     * this {@code Stand}, internal states included.
     *
     * <p>The entity states pass the {@linkplain ReadSideFilter read-side filters} of
     * the context before they reach the observer, as the states that
     * {@link #execute(Query, StreamObserver)} reads do. So the entity gets what the actor of
     * the query may see.
     *
     * @param query
     *         the instance of query
     * @param responseObserver
     *         the observer to feed the query results to
     * @throws InvalidRequestException
     *         if the query fails validation
     * @throws UnsupportedRequestException
     *         if this {@code Stand} does not serve the target type of the query
     */
    @Internal
    public void executeFromInside(Query query, StreamObserver<QueryResponse> responseObserver)
            throws InvalidRequestException, UnsupportedRequestException {
        insideQueryValidator.validate(query);
        run(query, responseObserver, readSideFilters, null);
    }

    /**
     * Reads the entity states that the query asks for, passes them through the given
     * filters, and feeds the response to the observer.
     *
     * <p>The filters learn about the given Application Query, if the query comes from
     * its handler.
     */
    private void run(Query query,
                     StreamObserver<QueryResponse> responseObserver,
                     ReadSideFilters filters,
                     @Nullable AppQuery enclosing) {
        var type = query.targetType();
        var queryProcessor = processorFor(type);

        var op = new QueryOperation(query) {
            @Override
            public void run() {
                Collection<EntityStateWithVersion> readResult = queryProcessor.process(query());
                var response = QueryResponse.newBuilder()
                        .addAllMessage(readResult)
                        .setResponse(Responses.ok())
                        .build();
                responseObserver.onNext(filters.applyToStates(response, query(), enclosing));
                responseObserver.onCompleted();
            }
        };
        op.execute();
    }

    /**
     * Registers the passed {@code Repository} as an entity type supplier.
     */
    public void registerTypeSupplier(Repository<?, ?> repository) {
        typeRegistry.register(repository);
    }

    @Override
    public boolean isOpen() {
        return typeRegistry.isOpen();
    }

    /**
     * Closes the {@code Stand} performing necessary cleanups.
     */
    @Override
    public void close() {
        typeRegistry.close();
    }

    /**
     * Factory method that determines a proper {@link QueryProcessor} implementation
     * depending on {@link TypeUrl} of the incoming {@link Query#getTarget()}.
     *
     * <p>As {@code Stand} accumulates the read-side updates from various repositories,
     * the {@code Query} processing varies a lot. The target type of the incoming {@code Query}
     * tells the {@code Stand} about the essence of the object queried. Thus making it possible
     * to pick a proper strategy for data fetch.
     *
     * @param type
     *         the target type of the {@code Query}
     * @return suitable implementation of {@code QueryProcessor}
     */
    private QueryProcessor processorFor(TypeUrl type) {
        var maybeRepo = typeRegistry.recordRepositoryOf(type);
        if (maybeRepo.isPresent()) {
            var recordRepo = maybeRepo.get();
            return new EntityQueryProcessor(recordRepo);
        }
        return NO_OP_PROCESSOR;
    }

    /**
     * Tells whether this {@code Stand} has the given subscription.
     *
     * <p>The subscription is looked up among those of the tenant of its topic.
     */
    @Internal
    public boolean hasSubscription(Subscription subscription) {
        checkNotNull(subscription);
        var tenantId = subscription.getTopic()
                                   .getContext()
                                   .getTenantId();
        var id = subscription.getId();
        return TenantAwareRunner.with(tenantId)
                                .evaluate(() -> subscriptionRegistry.containsId(id));
    }

    public static class Builder {

        /**
         * The multi-tenancy flag for the {@code Stand} to build.
         *
         * <p>The value of this field should be equal to that of the corresponding
         * {@linkplain io.spine.server.BoundedContextBuilder BoundedContextBuilder} and is not
         * supposed to be {@linkplain #setMultiTenant(boolean) set directly}.
         *
         * <p>If set directly, the value would be matched to the multi-tenancy flag of the
         * aggregating {@code BoundedContext}.
         */
        private @Nullable Boolean multiTenant;

        private final TypeRegistry typeRegistry = InMemoryTypeRegistry.newInstance();

        private @MonotonicNonNull SubscriptionRegistry subscriptionRegistry;
        private @MonotonicNonNull TopicValidator topicValidator;
        private @MonotonicNonNull QueryValidator queryValidator;
        private @MonotonicNonNull SubscriptionValidator subscriptionValidator;

        /**
         * The read-side filters of the context of the {@code Stand} to build.
         */
        private ReadSideFilters readSideFilters = ReadSideFilters.none();

        @CanIgnoreReturnValue
        @Internal
        public Builder setMultiTenant(boolean multiTenant) {
            this.multiTenant = multiTenant;
            return this;
        }

        /**
         * Sets the read-side filters of the context of the {@code Stand} to build.
         */
        @CanIgnoreReturnValue
        @Internal
        public Builder setReadSideFilters(ReadSideFilters filters) {
            this.readSideFilters = checkNotNull(filters);
            return this;
        }

        @CanIgnoreReturnValue
        @Internal
        public Builder withSubscriptionRegistryFrom(Stand other) {
            checkNotNull(other);
            this.subscriptionRegistry = checkNotNull(other.subscriptionRegistry);
            return this;
        }

        private boolean isMultiTenant() {
            return this.multiTenant != null && this.multiTenant;
        }

        private SubscriptionRegistry subscriptionRegistry() {
            return subscriptionRegistry;
        }

        private TopicValidator topicValidator() {
            return topicValidator;
        }

        private QueryValidator queryValidator() {
            return queryValidator;
        }

        private SubscriptionValidator subscriptionValidator() {
            return subscriptionValidator;
        }

        private TypeRegistry typeRegistry() {
            return typeRegistry;
        }

        /**
         * Builds an instance of {@code Stand}.
         *
         * <p>This method is supposed to be called internally when building the aggregating
         * {@code BoundedContext}.
         *
         * @return a new instance of {@code Stand}
         */
        @Internal
        public Stand build() {
            if (subscriptionRegistry == null) {
                subscriptionRegistry = MultiTenantSubscriptionRegistry.newInstance(isMultiTenant());
            }
            topicValidator = new TopicValidator(typeRegistry);
            queryValidator = new QueryValidator(typeRegistry, /* refuseInternal = */ true);
            subscriptionValidator = new SubscriptionValidator(subscriptionRegistry);

            var result = new Stand(this);
            return result;
        }
    }
}
