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
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcher;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.type.TypeUrl;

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
     * <p>Rejects the {@code EntityStateChanged} events of entity states internal to this context.
     */
    @Override
    public boolean canDispatch(EventEnvelope event) {
        if (!(event.message() instanceof EntityStateChanged update)) {
            return true;
        }
        // The update is posted in this context, for an entity it serves, so the type is known.
        var stateType = TypeUrl.parse(update.getEntity()
                                            .getTypeUrl());
        return !BusAdapter.isInternalState(stateType.getMessageClass());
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
