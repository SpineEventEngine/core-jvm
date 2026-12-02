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

package io.spine.server.integration;

import com.google.common.base.Objects;
import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Message;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcher;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityLifecycleEvent;
import io.spine.system.server.event.EventDispatchedMixin;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.dispatch.DispatchOutcomes.publishedToRemote;
import static io.spine.server.entity.model.StateClass.isInternalState;

/**
 * A subscriber to local {@code EventBus}, which publishes each matching domestic event to
 * a remote channel.
 *
 * <p>The events to subscribe are those that are required by other Bounded Contexts.
 * Their set is determined by the {@linkplain ExternalEventsWanted
 * configuration messages}, received by the associated instance of {@code IntegrationBroker}.
 */
final class DomesticEventPublisher implements EventDispatcher {

    private final ImmutableSet<EventClass> eventClasses;
    private final IntegrationBroker broker;

    DomesticEventPublisher(IntegrationBroker broker, EventClass messageClass) {
        this.broker = checkNotNull(broker);
        this.eventClasses = ImmutableSet.of(messageClass);
    }

    @Override
    public ImmutableSet<EventClass> messageClasses() {
        return eventClasses;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Rejects the lifecycle events of the entities whose states are internal to this context,
     * such as {@code EntityStateChanged} or {@code EntityDeleted}, which carry the state.
     * Also rejects the system events that carry such a lifecycle event as the dispatched event,
     * such as {@code EventDispatchedToSubscriber}.
     */
    @Override
    public boolean canDispatch(EventEnvelope event) {
        return event.isExternal() || !concernsInternalEntity(event.message());
    }

    /**
     * Tells if the given message of an event posted in this context is a lifecycle event of
     * an entity whose state is internal to this context, or a system event that carries such
     * an event, however deeply nested.
     *
     * <p>The search stops at a carried event that came from another context. That event,
     * with everything nested in it, belongs to the other context, which publishes no events of
     * its internal entities. The types of its messages may also be unknown here, so the search
     * does not unpack them.
     */
    private static boolean concernsInternalEntity(Message message) {
        if (message instanceof EntityLifecycleEvent event) {
            return isOfInternalEntity(event);
        }
        if (!(message instanceof EventDispatchedMixin dispatched)) {
            return false;
        }
        var carried = dispatched.getPayload();
        var fromOtherContext = carried.context()
                                      .getExternal();
        return !fromOtherContext && concernsInternalEntity(carried.enclosedMessage());
    }

    /**
     * Tells if the given lifecycle event, posted in this context, is of an entity whose state
     * is internal.
     */
    private static boolean isOfInternalEntity(EntityLifecycleEvent event) {
        // The event is posted in this context, for an entity it serves, so the type is known.
        var stateClass = event.entityType()
                              .getMessageClass();
        return isInternalState(stateClass);
    }

    @Override
    public DispatchOutcome dispatch(EventEnvelope event) {
        broker.publish(event);
        return publishedToRemote(event);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The publisher passes to other contexts only the events posted in its own context,
     * so that events do not travel back and forth between the contexts.
     */
    @Override
    public boolean takesEventsOfOtherContexts() {
        return false;
    }

    @Override
    public boolean equals(Object o) {
        return (this == o) ||
                ((o instanceof DomesticEventPublisher publisher) &&
                        Objects.equal(eventClasses, publisher.eventClasses));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(eventClasses);
    }
}
