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
import io.spine.annotation.Internal;
import io.spine.type.MessageClass;

/**
 * A {@link MessageEnvelope} that knows about its origin message class.
 *
 * @param <I>
 *         the type of the envelope identifiers
 * @param <T>
 *         the type of the objects wrapping the original message
 * @param <C>
 *         the type of the message contexts
 */
@Internal
public interface EnvelopeWithOrigin<I extends Message, T, C extends Message>
        extends MessageEnvelope<I, T, C> {

    /**
     * Obtains the class of the origin message of this message.
     *
     * @return the class of origin message or {@link EmptyClass} if the origin message type
     *         is unknown
     */
    MessageClass<?> originClass();
}
