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

package io.spine.server.transport;

import io.spine.annotation.SPI;
import io.spine.server.Closeable;

/**
 * A factory for creating channel-based transport for {@code Message} inter-exchange between the
 * current deployment component and other application parts.
 *
 * <p>Inspired by the
 * <a href="https://www.enterpriseintegrationpatterns.com/patterns/messaging/PublishSubscribeChannel.html">
 * Publish-Subscribe Channel</a> pattern.
 */
@SPI
public interface TransportFactory extends Closeable {

    /**
     * Creates a {@link Publisher} channel with the given ID.
     *
     * @param id
     *         the identifier of the resulting channel
     * @return a new {@code Publisher} instance
     */
    Publisher createPublisher(ChannelId id);

    /**
     * Creates a {@link Subscriber} channel with the given ID.
     *
     * @param id
     *         the identifier of the resulting channel
     * @return a new {@code Subscriber} instance
     */
    Subscriber createSubscriber(ChannelId id);
}
