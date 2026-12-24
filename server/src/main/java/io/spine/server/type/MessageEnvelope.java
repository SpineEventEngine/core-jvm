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

package io.spine.server.type;

import com.google.protobuf.Message;
import io.spine.core.Origin;
import io.spine.type.MessageClass;

/**
 * A common interface for obtaining messages from wrapping objects.
 *
 * @param <I>
 *         the type of the message ID
 * @param <T>
 *         the type of the object that wraps a message
 * @param <C>
 *         the type of the message context
 */
public interface MessageEnvelope<I extends Message, T, C extends Message> {

    /**
     * The ID of the message.
     */
    I id();

    /**
     * Obtains the object that contains the message of interest.
     */
    T outerObject();

    /**
     * Obtains the message.
     */
    Message message();

    /**
     * Obtains the message class.
     */
    MessageClass<?> messageClass();

    /**
     * Obtains the context of the message.
     */
    C context();

    /**
     * Packs this message as an {@link Origin} of an event.
     */
    Origin asMessageOrigin();
}
