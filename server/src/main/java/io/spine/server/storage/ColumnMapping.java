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

package io.spine.server.storage;

import org.jspecify.annotations.Nullable;

/**
 * The value mapping rules of record {@linkplain io.spine.query.Column columns}.
 *
 * <p>A {@link ColumnTypeMapping} allows mapping column values of a certain type to their value
 * in the storage.
 *
 * <p>Since there is a limited set of possible column types, in most non-testing scenarios it will
 * be more convenient to extend {@link AbstractColumnMapping} than to implement
 * this interface directly.
 *
 * @param <R>
 *         a supertype of all stored values
 */
public interface ColumnMapping<R> {

    /**
     * Obtains the mapping rules for the given type.
     *
     * @param <T>
     *         the column type
     * @throws IllegalArgumentException
     *         if the mapping for the specified type cannot be found
     */
    <T> ColumnTypeMapping<T, ? extends R> of(Class<T> type);

    /**
     * Obtains the mapping rules of {@code null}.
     */
    ColumnTypeMapping<? extends @Nullable Object, ? extends @Nullable R> ofNull();
}
