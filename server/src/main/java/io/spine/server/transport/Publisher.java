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

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Any;
import io.spine.core.Ack;
import io.spine.server.integration.ExternalMessage;

/**
 * Publisher of messages of a specific type.
 *
 * <p>There can be many publishers per message type.
 */
public interface Publisher extends MessageChannel {

    /**
     * Publishes a given {@code ExternalMessage} to the channel under a given ID.
     *
     * @param id      an ID of the message packed into {@linkplain Any}.
     * @param message the message to publish
     * @return an acknowledgment of message publishing
     * @see Ack
     */
    @CanIgnoreReturnValue
    Ack publish(Any id, ExternalMessage message);
}
