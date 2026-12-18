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

import io.spine.base.EntityState;
import io.spine.core.EmptyContext;

import java.util.function.Consumer;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Represents an operation that accepts a state of an entity.
 *
 * @param <S>
 *         the type of the entity state
 */
@FunctionalInterface
public interface StateConsumer<S extends EntityState<?>>
        extends Consumer<S>, MessageConsumer<S, EmptyContext> {

    static <S extends EntityState<?>> StateConsumer<S> from(Consumer<S> consumer) {
        checkNotNull(consumer);
        return DelegatingConsumer.ofState(consumer);
    }

    @Override
    default void accept(S s, EmptyContext ignored) {
        accept(s);
    }
}
