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

import io.spine.server.bus.Listener;
import io.spine.server.type.EventEnvelope;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.type.TypeNameExts.toTypeUrl;

/**
 * An Event {@link Listener} that propagates events to subscribers of
 * {@link io.spine.server.SubscriptionService}.
 *
 * <p>Skips the events that came to the context from another context. A subscription to
 * an event type is kept in every context whose tenancy fits it, and only the context where
 * an event was posted passes the event to the subscribers, so each subscriber gets it once.
 *
 * <p>This also keeps the events of a
 * {@link io.spine.server.integration.ThirdPartyContext ThirdPartyContext} from the subscribers,
 * on purpose. A third-party context does not post the events it emits, and the contexts that
 * take them skip them as events of another context. The documentation of
 * {@code ThirdPartyContext} tells why.
 */
final class EventTap implements Listener<EventEnvelope> {

    /**
     * Manages the subscriptions for this instance of {@code Stand}.
     */
    private final SubscriptionRegistry subscriptionRegistry;

    EventTap(SubscriptionRegistry subscriptionRegistry) {
        this.subscriptionRegistry = checkNotNull(subscriptionRegistry);
    }

    @Override
    public void accept(EventEnvelope event) {
        var typeUrl = toTypeUrl(event.messageTypeName());
        if (!event.isExternal() && subscriptionRegistry.hasType(typeUrl)) {
            subscriptionRegistry.byType(typeUrl)
                                .stream()
                                .filter(SubscriptionRecord::isActive)
                                .forEach(record -> record.update(event));
        }
    }
}
