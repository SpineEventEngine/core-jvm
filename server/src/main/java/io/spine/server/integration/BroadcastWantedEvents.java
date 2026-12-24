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

import com.google.common.collect.ImmutableSet;
import io.spine.core.BoundedContextName;
import io.spine.server.transport.Publisher;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Notifies other Bounded Contexts that this Bounded Context now requests some set of external
 * domain events for consumption.
 */
final class BroadcastWantedEvents {

    private final BoundedContextName context;
    private final Publisher publisher;

    private ImmutableSet<ExternalEventType> wantedEvents = ImmutableSet.of();

    /**
     * Creates a new instance of this broadcast.
     *
     * @param context
     *         the name of the Bounded Context from which the broadcast is performed
     * @param channel
     *         the channel for broadcasting
     */
    BroadcastWantedEvents(BoundedContextName context, Publisher channel) {
        this.context = checkNotNull(context);
        this.publisher = checkNotNull(channel);
    }

    /**
     * Notifies other Bounded Contexts about a change in the types of wanted events.
     *
     * <p>If the given {@code newTypes} are the same as those known to this instance previously,
     * the notification is not sent.
     *
     * @param newTypes
     *         types of external events that are consumed by the bounded context
     */
    synchronized void onEventsChanged(ImmutableSet<ExternalEventType> newTypes) {
        checkNotNull(newTypes);
        if (wantedEvents.equals(newTypes)) {
            return;
        }
        wantedEvents = newTypes;
        send();
    }

    /**
     * Notifies other Bounded Contexts about the domain events for which
     * it has {@code external} subscribers.
     */
    synchronized void send() {
        var request = ExternalEventsWanted.newBuilder()
                .addAllType(wantedEvents)
                .build();
        var wrapped = ExternalMessages.of(request, context);
        publisher.publish(wrapped.getId(), wrapped);
    }
}
