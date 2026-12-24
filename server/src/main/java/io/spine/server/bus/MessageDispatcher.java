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

package io.spine.server.bus;

import com.google.common.collect.ImmutableSet;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.MessageEnvelope;
import io.spine.type.MessageClass;

/**
 * A dispatcher of a message.
 *
 * @param <C>
 *         the type of message class of dispatched messages
 * @param <E>
 *         the type of the message envelopes
 */
public interface MessageDispatcher<C extends MessageClass<?>, E extends MessageEnvelope<?, ?, ?>> {

    /**
     * Obtains a set of message classes that can be processed by this dispatcher.
     *
     * @return a non-empty set of message classes
     */
    ImmutableSet<C> messageClasses();

    /**
     * Dispatches the message contained in the given envelope and returns the outcome.
     *
     * @param envelope
     *         the envelope with the message
     * @return the outcome of dispatching
     */
    DispatchOutcome dispatch(E envelope);

    /**
     * Checks if this dispatcher can dispatch the given message.
     *
     * <p>This method does not check that the type of the message is one of
     * the {@linkplain #messageClasses() dispatched message classes}. Instead, it validates
     * the message against some custom rules of this dispatcher.
     *
     * <p>Extend this method to forbid messages from being dispatched to this instance.
     *
     * @param envelope
     *         the message to check
     * @return {@code true} if the given message can be dispatched by this dispatcher,
     *         {@code false} otherwise
     */
    default boolean canDispatch(E envelope) {
        return true;
    }
}
