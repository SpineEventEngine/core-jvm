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
import io.spine.server.transport.PublisherHub;
import io.spine.server.transport.Subscriber;
import io.spine.server.transport.SubscriberHub;

import java.util.Set;

/**
 * Connections to the transport layer made from a certain Bounded Context.
 */
final class TransportLink {

    private final BoundedContextName context;
    private final SubscriberHub subscriberHub;
    private final PublisherHub publisherHub;

    /**
     * Creates a new link with the name of the Bounded Context that establishes it.
     *
     * <p>Operates on top of the passed hubs of {@code Subscriber}s and {@code Publisher}s.
     */
    TransportLink(BoundedContextName context,
                  SubscriberHub subscriberHub,
                  PublisherHub publisherHub) {
        this.context = context;
        this.subscriberHub = subscriberHub;
        this.publisherHub = publisherHub;
    }

    /**
     * Obtains the publisher for the given channel ID.
     */
    Publisher publisher(ChannelId channel) {
        var result = publisherHub.get(channel);
        return result;
    }

    /**
     * Obtains the subscriber for the given channel ID.
     */
    Subscriber subscriber(ChannelId channel) {
        var result = subscriberHub.get(channel);
        return result;
    }

    /**
     * Returns the name of the Bounded Context that established this link.
     */
    BoundedContextName context() {
        return context;
    }

    /**
     * Returns all channels that currently exist in the subscriber hub used in this link.
     */
    Set<ChannelId> subscriptionChannels() {
        return subscriberHub.ids();
    }
}
