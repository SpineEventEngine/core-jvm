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

import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Publisher;
import io.spine.server.transport.Subscriber;

/**
 * An exchange that uses a single channel for inbound and outbound traffic.
 */
abstract class SingleChannelExchange extends AbstractExchange {

    /**
     * Creates a new exchange that uses the passed link.
     */
    SingleChannelExchange(TransportLink link) {
        super(link);
    }

    /**
     * Returns the subscriber of this exchange.
     */
    final Subscriber subscriber() {
        var result = subscriber(channel());
        return result;
    }

    /**
     * Returns the publisher of this exchange.
     */
    final Publisher publisher() {
        var result = publisher(channel());
        return result;
    }

    /**
     * Returns the ID of the channel participating in the exchange.
     *
     * <p>Both publish and subscribe operations are performed via the channel with the returned ID.
     */
    abstract ChannelId channel();
}
