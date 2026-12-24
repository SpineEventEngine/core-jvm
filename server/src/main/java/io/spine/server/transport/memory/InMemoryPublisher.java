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

package io.spine.server.transport.memory;

import com.google.protobuf.Any;
import io.spine.core.Ack;
import io.spine.server.integration.ExternalMessage;
import io.spine.server.transport.AbstractChannel;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Publisher;
import io.spine.server.transport.Subscriber;

import java.util.function.Function;

import static io.spine.server.bus.MessageIdExtensions.acknowledge;

/**
 * An in-memory implementation of the {@link Publisher}.
 *
 * <p>To use only in scope of the same JVM as {@linkplain InMemorySubscriber subscribers}.
 */
public final class InMemoryPublisher extends AbstractChannel implements Publisher {

    /**
     * A provider of subscribers per message type.
     */
    private final Function<ChannelId, Iterable<Subscriber>> subscriberProvider;

    InMemoryPublisher(ChannelId id, Function<ChannelId, Iterable<Subscriber>> provider) {
        super(id);
        this.subscriberProvider = provider;
    }

    @Override
    public Ack publish(Any messageId, ExternalMessage message) {
        var localSubscribers = subscribers();
        for (var localSubscriber : localSubscribers) {
            localSubscriber.onMessage(message);
        }
        return acknowledge(messageId);
    }

    private Iterable<Subscriber> subscribers() {
        return subscriberProvider.apply(id());
    }

    /**
     * Always returns {@code false} as publishers don't get stale.
     *
     * @return {@code false} always.
     */
    @Override
    public boolean isStale() {
        return false;
    }

    /**
     * Does nothing as there are no resources to close in the in-memory implementation.
     */
    @Override
    public void close() {
        // Do nothing.
    }
}
