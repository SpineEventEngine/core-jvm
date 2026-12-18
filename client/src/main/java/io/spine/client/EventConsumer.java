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

import io.spine.base.EventMessage;
import io.spine.core.EventContext;

import java.util.function.Consumer;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Represents an operation that accepts an event message and its context.
 *
 * @param <E>
 *         the type of the event message
 */
@FunctionalInterface
public interface EventConsumer<E extends EventMessage> extends MessageConsumer<E, EventContext> {

    /** Converts the passed consumer of the event message to {@code EventConsumer}. */
    static <E extends EventMessage> EventConsumer<E> from(Consumer<E> consumer) {
        checkNotNull(consumer);
        return DelegatingConsumer.ofEvent(consumer);
    }
}
