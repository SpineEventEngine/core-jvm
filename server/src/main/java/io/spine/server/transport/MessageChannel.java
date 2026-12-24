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

import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.core.TypeUrlFields.typeNameIn;

/**
 * A channel dedicated to exchanging the messages.
 */
public interface MessageChannel extends AutoCloseable {

    /**
     * Obtains the channel identifier.
     */
    ChannelId id();

    /**
     * Allows understanding whether this channel is stale and can be closed.
     *
     * @return {@code true} if the channel is stale, {@code false} otherwise
     */
    boolean isStale();

    /**
     * Obtains the type name of the messages transferred through this channel.
     */
    default TypeName targetType() {
        var channelId = id();
        return typeNameIn(channelId.getTargetType());
    }

    /**
     * Converts the given message type into a {@link ChannelId}.
     *
     * @param messageType
     *         the type name of the messages transmitted through the channel
     * @return channel ID
     */
    static ChannelId channelIdFor(TypeName messageType) {
        checkNotNull(messageType);
        var channelId = ChannelId.newBuilder()
                .setTargetType(messageType.value())
                .build();
        return channelId;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides to remove the checked exception from the signature.
     */
    @Override
    void close();
}
