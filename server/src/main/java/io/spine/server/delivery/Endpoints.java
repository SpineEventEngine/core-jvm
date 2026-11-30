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

package io.spine.server.delivery;

import io.spine.server.type.SignalEnvelope;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The {@linkplain LazyEndpoint endpoints} configured as destinations for
 * a certain {@linkplain io.spine.server.delivery.InboxLabel label}.
 *
 * @param <I>
 *         the type of identifier of the endpoint targets
 * @param <M>
 *         the type of the message envelope served by the endpoint
 */
final class Endpoints<I, M extends SignalEnvelope<?, ?, ?>> {

    private final Map<InboxLabel, LazyEndpoint<I, M>> endpoints =
            new EnumMap<>(InboxLabel.class);

    /**
     * Adds a lazy-initializable endpoint with a respective label.
     */
    void add(InboxLabel label, LazyEndpoint<I, M> lazyEndpoint) {
        endpoints.put(label, lazyEndpoint);
    }

    /**
     * Obtains the message endpoint for the given label and the envelope.
     *
     * <p>Returns {@code Optional.empty()} if there was no such label added previously.
     */
    Optional<MessageEndpoint<I, M>> get(InboxLabel label, M envelope) {
        if (!endpoints.containsKey(label)) {
            return Optional.empty();
        }
        return Optional.of(endpoints.get(label)
                                    .apply(envelope));
    }

    /**
     * Tells if there are any endpoints configured.
     */
    boolean isEmpty() {
        return endpoints.isEmpty();
    }
}
