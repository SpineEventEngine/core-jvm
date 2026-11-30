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

import io.spine.annotation.Internal;
import io.spine.query.ColumnName;
import io.spine.query.CustomColumn;
import io.spine.reflect.GenericTypeIndex;

import java.util.function.Supplier;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A common type for the lifecycle column definitions that are declared as a part of a client-side
 * query language.
 *
 * @param <V>
 *         the type of column values
 * @apiNote Unlike other types of {@link io.spine.query.Column Column}s, the descendants of
 *         this type are intended just to introduce the definitions of columns into the query DSL.
 *         Therefore, the API for obtaining the column values from entities and entity records
 *         is disabled by explicitly throwing an {@code IllegalStateException} in the
 *         respective method.
 */
@Internal
@SuppressWarnings("AbstractClassWithoutAbstractMethods")    /* Must not be instantiated. */
public abstract class EntityLifecycleColumn<V> extends CustomColumn<Supplier<V>, V> {

    private final ColumnName name;

    private final Class<V> valueType;

    /**
     * Creates an instance of this class with the passed name of the column.
     */
    @SuppressWarnings("unchecked")   /* Ensured by the declaration of the generic parameter. */
    EntityLifecycleColumn(String name) {
        super();
        this.name = ColumnName.of(name);
        this.valueType = (Class<V>) GenericParameter.VALUE.argumentIn(getClass());
    }

    @Override
    public Class<V> type() {
        return valueType;
    }

    @Override
    public ColumnName name() {
        return name;
    }

    /**
     * Always throws an {@code IllegalStateException}.
     *
     * <p>The descendant types of this class are designed to be a part of the query DSL,
     * but not the real means to extract column values. Therefore, the implementation of this method
     * prohibits obtaining the column values.
     *
     * @throws IllegalStateException
     *         always
     */
    @Override
    public final V valueIn(Supplier<V> source) {
        throw newIllegalStateException("`EntityLifecycleColumn.valueIn(..)` " +
                                               "must not be called directly.");
    }

    /**
     * Returns the name of the column as a {@code String}.
     */
    @Override
    public String toString() {
        return name.value();
    }

    /**
     * Enumeration of generic type parameters of this class.
     */
    @SuppressWarnings("rawtypes")
    private enum GenericParameter implements GenericTypeIndex<EntityLifecycleColumn> {

        /** The index of the generic type {@code <V>}. */
        VALUE(0);

        private final int index;

        GenericParameter(int index) {
            this.index = index;
        }

        @Override
        public int index() {
            return this.index;
        }
    }
}
