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

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Publisher;
import io.spine.server.transport.Subscriber;
import io.spine.server.transport.TransportFactory;

import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Multimaps.synchronizedMultimap;

/**
 * In-memory implementation of the {@link TransportFactory}.
 *
 * <p>Publishers and subscribers must be in the same JVM.
 * Therefore, this factory's usage should be limited to tests.
 */
public class InMemoryTransportFactory implements TransportFactory {

    /**
     * An in-memory storage of subscribers per message class.
     */
    private final Multimap<ChannelId, Subscriber> subscribers =
            synchronizedMultimap(HashMultimap.create());

    /** Turns {@code true} upon {@linkplain #close() closing} the factory. */
    private boolean closed;

    /** Prevents direct instantiation from outside the inheritance tree. */
    protected InMemoryTransportFactory() {
    }

    /**
     * Creates a new instance of {@code InMemoryTransportFactory}.
     *
     * @return a new instance of this factory
     */
    public static InMemoryTransportFactory newInstance() {
        return new InMemoryTransportFactory();
    }

    @Override
    public final synchronized Publisher createPublisher(ChannelId id) {
        checkNotNull(id);
        var result = new InMemoryPublisher(id, providerOf(subscribers()));
        return result;
    }

    @Override
    public final synchronized Subscriber createSubscriber(ChannelId id) {
        checkNotNull(id);
        var subscriber = newSubscriber(id);
        subscribers().put(id, subscriber);
        return subscriber;
    }

    /**
     * Creates a new instance of subscriber.
     *
     * <p>The descendants may override this method to customize the implementation of subscribers
     * to use within this {@code TransportFactory} instance.
     *
     * @param id
     *         the identifier of the resulting subscriber
     * @return an instance of a subscriber
     */
    protected Subscriber newSubscriber(ChannelId id) {
        checkNotNull(id);
        return new InMemorySubscriber(id);
    }

    /**
     * Wraps currently registered in-memory subscribers into a function that returns a subset
     * of subscribers per message type.
     *
     * @param subscribers
     *         currently registered subscribers
     * @return a provider function allowing fetching subscribers by the message type
     */
    private static Function<ChannelId, Iterable<Subscriber>>
    providerOf(Multimap<ChannelId, Subscriber> subscribers) {
        return channelId -> {
            checkNotNull(channelId);
            return subscribers.get(channelId);
        };
    }

    @Override
    public synchronized boolean isOpen() {
        return !closed;
    }

    private synchronized Multimap<ChannelId, Subscriber> subscribers() {
        checkOpen();
        return subscribers;
    }

    @Override
    public synchronized void close() {
        closed = true;
        subscribers.clear();
    }
}
