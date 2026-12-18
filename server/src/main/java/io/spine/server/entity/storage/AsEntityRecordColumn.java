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

package io.spine.server.entity.storage;

import com.google.errorprone.annotations.Immutable;
import io.spine.query.Column;
import io.spine.query.RecordColumn;
import io.spine.server.entity.EntityRecord;

import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * Utility that creates views on the {@linkplain Column columns} posting them as instances
 * of {@link RecordColumn}s.
 *
 * <p>Such a "type cast" is required in order to adapt all the column types available
 * to the framework users into the {@code RecordColumn}s, which are used in
 * {@linkplain io.spine.query.RecordQuery the common data structures} for
 * {@linkplain io.spine.server.storage.RecordStorage storage and retrieval} of the records' data.
 */
final class AsEntityRecordColumn {

    /**
     * Prevents the instantiation of this utility.
     */
    private AsEntityRecordColumn() {
    }

    /**
     * Creates a view on the given column as on a record column of an {@link EntityRecord}
     * with the given type of values.
     *
     * <p>A value of the resulting column is determined by the passed getter.
     *
     * @param original
     *         the column to create a view for
     * @param typeOfValues
     *         the type of the column values
     * @param getter
     *         the getter returning the value of the resulting column view
     * @param <V>
     *         the type of the column values
     * @return a view on the column
     */
    @SuppressWarnings("Immutable")
    static <V> RecordColumn<EntityRecord, V>
    apply(Column<?, ?> original, Class<V> typeOfValues, Function<EntityRecord, V> getter) {
        checkNotNull(original);
        checkNotNull(typeOfValues);
        var columnName = columnName(original);
        return RecordColumn.create(columnName, typeOfValues, getter::apply);
    }

    /**
     * Creates a view on the given column as on the record column of an {@linkplain EntityRecord}
     * with the {@code Object} values.
     *
     * <p>The resulting view loses an ability to {@linkplain Column#valueIn(Object) obtain
     * the values from the record instance}.
     *
     * @param original
     *         the column to create a view for
     * @return a view on the column
     */
    static <V> RecordColumn<EntityRecord, V> apply(Column<?, V> original) {
        var type = original.type();
        return apply(original, type);
    }

    /**
     * Creates a view on the given column as on a record column of an {@link EntityRecord}
     * with the given type of values.
     *
     * <p>The resulting view loses an ability to {@linkplain Column#valueIn(Object) obtain
     * the values from the record instance}.
     *
     * @param original
     *         the column to create a view for
     * @param typeOfValues
     *         the type of the column values
     * @param <V>
     *         the type of the column values
     * @return a view on the column
     */
    private static <V> RecordColumn<EntityRecord, V>
    apply(Column<?, ?> original, Class<V> typeOfValues) {
        return apply(original, typeOfValues, new NoGetter<>());
    }

    private static String columnName(Column<?, ?> original) {
        return original.name()
                       .value();
    }

    /**
     * Returns the getter that always throws an {@link IllegalStateException} upon invocation.
     *
     * @param <V>
     *         the type of the column values
     */
    @Immutable
    private static final class NoGetter<V> implements Column.Getter<EntityRecord, V> {

        @Override
        public V apply(EntityRecord record) {
            throw newIllegalStateException("`EntityRecordColumn`s do not have getters.");
        }
    }
}
