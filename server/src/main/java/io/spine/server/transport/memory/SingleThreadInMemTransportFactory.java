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

import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Subscriber;

/**
 * The implementation of {@link io.spine.server.transport.TransportFactory TransportFactory}
 * that uses {@linkplain SingleThreadInMemSubscriber single-thread subscribers}.
 *
 * @deprecated Please use {@link InMemoryTransportFactory} instead.
 *         This class will be removed.
 */
@Deprecated
public class SingleThreadInMemTransportFactory extends InMemoryTransportFactory {

    protected SingleThreadInMemTransportFactory() {
        super();
    }

    public static SingleThreadInMemTransportFactory newInstance() {
        return new SingleThreadInMemTransportFactory();
    }

    @Override
    protected Subscriber newSubscriber(ChannelId channelId) {
        return new SingleThreadInMemSubscriber(channelId);
    }
}
