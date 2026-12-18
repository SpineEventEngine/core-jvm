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

import io.spine.server.type.MessageEnvelope;
import io.spine.type.MessageClass;

/**
 * A delegate of a {@link DelegatingDispatcher}.
 *
 * <p>This is a common interface for objects that need to dispatch messages of
 * one kind (e.g., events), but are unable to implement {@link MessageDispatcher} because
 * they already implement this interface with generic parameters for another
 * kind of messages (e.g., commands).
 *
 * @param <C>
 *         the type of the dispatched message class
 * @param <E>
 *         the type of the message envelope
 * @apiNote
 *      This interface does not extend {@link MessageDispatcher} in order to allow implementing
 *      a "native" dispatching interface and this delegation interface in one class.
 *
 *      <p>The generic parameters are the same as the ones of {@link MessageDispatcher} and
 *      a {@link DelegatingDispatcher} to which this delegate belongs.
 *      Even though they are not used in this interface directly,
 *      they bring semantic meaning to the interface and code clarity at the usage sites.
 * @see DelegatingDispatcher
 */
@SuppressWarnings("unused") // see the API note above.
public interface DispatcherDelegate<C extends MessageClass<?>, E extends MessageEnvelope<?, ?, ?>> {
}
