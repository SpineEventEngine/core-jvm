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
import io.spine.core.Event;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcher;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.system.server.event.EventDispatchedToReactor;
import io.spine.system.server.event.EventDispatchedToSubscriber;
import io.spine.system.server.event.EventImported;
import io.spine.type.TypeUrl;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.dispatch.DispatchOutcomes.publishedToRemote;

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
     * <p>Rejects the {@code EntityStateChanged} events of entity states internal to this context,
     * and the system events that carry such an update, such as the report of its dispatching
     * to a subscriber.
     */
    @Override
    public boolean canDispatch(EventEnvelope event) {
        return !carriesInternalState(event.message(), event.isExternal());
    }

    /**
     * Tells if the given event message is an update of an internal entity state of this context,
     * or a system event that carries such an update, however deeply nested.
     *
     * @param message
     *         the event message to check
     * @param external
     *         whether the event came from another context
     */
    private static boolean carriesInternalState(Message message, boolean external) {
        if (message instanceof EntityStateChanged update) {
            // Other contexts publish no updates of their internal states.
            return !external && isInternalUpdate(update);
        }
        var carried = carriedEvent(message);
        if (carried == null) {
            return false;
        }
        var carriedExternal = carried.context()
                                     .getExternal();
        return carriesInternalState(carried.enclosedMessage(), carriedExternal);
    }

    /**
     * Tells if the given update, posted in this context, is of an internal entity state.
     */
    private static boolean isInternalUpdate(EntityStateChanged update) {
        // The update is posted in this context, for an entity it serves, so the type is known.
        var stateType = TypeUrl.parse(update.getEntity()
                                            .getTypeUrl());
        return BusAdapter.isInternalState(stateType.getMessageClass());
    }

    /**
     * Obtains the event that the given system event reports, together with all its data.
     *
     * @return the reported event, or {@code null} if the given message carries no event
     */
    private static @Nullable Event carriedEvent(Message message) {
        if (message instanceof EventDispatchedToSubscriber dispatched) {
            return dispatched.getPayload();
        }
        if (message instanceof EventDispatchedToReactor dispatched) {
            return dispatched.getPayload();
        }
        if (message instanceof EventImported imported) {
            return imported.getPayload();
        }
        return null;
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
