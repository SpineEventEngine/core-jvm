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

package io.spine.client;

import com.google.protobuf.Message;
import io.spine.base.MessageContext;

import java.util.function.BiConsumer;

/**
 * Functional interface for consumers of messages.
 *
 * @param <M>
 *         the type of the messages consumed
 * @param <C>
 *         the type of the context of messages
 * @apiNote This type is {@code public}, as it is a part of the {@code Client} API.
 *         See {@link CommandRequest#onConsumingError(ConsumerErrorHandler)
 *         CommandRequest.onConsumingError(..)} and {@link ConsumerErrorHandler} for usages.
 */
@FunctionalInterface
public interface MessageConsumer<M extends Message, C extends MessageContext>
        extends BiConsumer<M, C> {
}
