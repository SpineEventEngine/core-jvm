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

package io.spine.server.command.model;

import com.google.errorprone.annotations.Immutable;
import io.spine.server.model.CommandEmitter;
import io.spine.server.type.MessageEnvelope;
import io.spine.type.MessageClass;

/**
 * Base interface for methods that generate one or more command messages in response to
 * an incoming message.
 *
 * @param <T>
 *         the type of the target object
 * @param <M>
 *         the type of the message class
 * @param <E>
 *         the type of the message envelope, in which the incoming message is wrapped
 */
@Immutable
public interface CommandingMethod<T,
                                  M extends MessageClass<?>,
                                  E extends MessageEnvelope<?, ?, ?>>
        extends CommandEmitter<T, M, E> {
}
