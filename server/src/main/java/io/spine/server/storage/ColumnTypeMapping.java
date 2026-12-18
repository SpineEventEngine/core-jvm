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

import io.spine.annotation.Internal;

import java.util.function.Function;

/**
 * A persistence strategy of an entity {@linkplain io.spine.query.Column column}.
 *
 * <p>Maps a column value to a stored value of type {@code R}.
 *
 * @param <T>
 *         the column type
 * @param <R>
 *         the "persist as" type
 */
public interface ColumnTypeMapping<T, R> extends Function<T, R> {

    /**
     * A convenience alias for {@code #apply(T)}.
     *
     * <p>Can be used when the object is known to be of type {@code T} but can't be cast to it
     * explicitly (e.g. in case of wildcard arguments).
     */
    @Internal
    @SuppressWarnings("unchecked") // See doc.
    default R applyTo(Object object) {
        var value = (T) object;
        return apply(value);
    }

    static <T> ColumnTypeMapping<T, T> identity() {
        return t -> t;
    }
}
