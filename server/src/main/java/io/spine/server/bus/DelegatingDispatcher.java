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

import io.spine.annotation.Internal;
import io.spine.server.type.MessageEnvelope;
import io.spine.type.MessageClass;

/**
 * A dispatcher that passes the responsibilities to its {@linkplain #delegate() delegate}.
 *
 * @param <C>
 *         the type of the message class
 * @param <E>
 *         the type of the message envelope
 * @see DispatcherDelegate
 */
@Internal
public interface DelegatingDispatcher<C extends MessageClass<?>,
                                      E extends MessageEnvelope<?, ?, ?>>
        extends MessageDispatcher<C, E> {

    /**
     * Obtains the dispatcher to which the messages should be delegated.
     */
    DispatcherDelegate<C, E> delegate();
}
