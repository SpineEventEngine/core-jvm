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

package io.spine.server.trace;

import io.spine.core.MessageId;
import io.spine.core.Signal;
import io.spine.system.server.EntityTypeName;

/**
 * A tracer of a single signal.
 *
 * <p>Implementations may choose to generate traces on {@link #processedBy} or on {@code close()}
 * for bulk processing.
 */
public interface Tracer extends AutoCloseable {

    /**
     * Obtains the traced signal message.
     */
    Signal<?, ?, ?> signal();

    /**
     * Marks the message to be processed by an entity with the given {@link MessageId}.
     *
     * <p>This method is invoked after the message is processed.
     *
     * @param receiver
     *         the entity handling the signal
     * @param receiverType
     *         the class of the entity handling the signal
     */
    void processedBy(MessageId receiver, EntityTypeName receiverType);
}
