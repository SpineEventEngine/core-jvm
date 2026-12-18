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

import io.spine.core.BoundedContextName;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Publisher;
import io.spine.server.transport.Subscriber;

import java.util.Set;

/**
 * Two-way communication bridge established from some Bounded Context to the transport.
 */
abstract class AbstractExchange {

    private final TransportLink link;

    /**
     * Creates a new exchange that uses the passed link.
     */
    AbstractExchange(TransportLink link) {
        this.link = link;
    }

    /**
     * Returns the name of the Bounded Context that uses this exchange.
     */
    protected final BoundedContextName context() {
        return link.context();
    }

    /**
     * Returns the IDs of all channels used for subscribing through the underlying link.
     */
    final Set<ChannelId> subscriptionChannels() {
        return link.subscriptionChannels();
    }

    /**
     * Returns the subscriber for the passed ID of the channel.
     */
    final Subscriber subscriber(ChannelId channel) {
        var result = link.subscriber(channel);
        return result;
    }

    /**
     * Returns the publisher for the passed ID of the channel.
     */
    final Publisher publisher(ChannelId channel) {
        var result = link.publisher(channel);
        return result;
    }
}
