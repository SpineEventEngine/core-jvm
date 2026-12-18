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
import io.spine.client.Filter.Operator;
import io.spine.query.EntityColumn;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.client.Filter.Operator.EQUAL;
import static io.spine.client.Filter.Operator.GREATER_OR_EQUAL;
import static io.spine.client.Filter.Operator.GREATER_THAN;
import static io.spine.client.Filter.Operator.LESS_OR_EQUAL;
import static io.spine.client.Filter.Operator.LESS_THAN;
import static io.spine.client.Filters.checkSupportedOrderingComparisonType;
import static io.spine.client.Filters.createFilter;

/**
 * A query filter that targets a {@linkplain EntityColumn column} of an entity.
 *
 * @deprecated This type is deprecated. Use {@linkplain io.spine.query.EntityQuery entity queries}
 *         instead. See {@code io.spine.query} package documentation for more details on usage.
 */
@Deprecated
public final class QueryFilter extends TypedFilter<EntityState<?>> {

    @Serial
    private static final long serialVersionUID = 0L;

    private QueryFilter(EntityColumn<?, ?> column, Object expected, Operator operator) {
        super(createFilter(column.name(), expected, operator));
    }

    /**
     * Creates a new equality filter.
     *
     * @param column
     *         the entity column from which the actual value is taken
     * @param value
     *         the expected value
     * @param <V>
     *         the type of the column values
     */
    public static <V> QueryFilter eq(EntityColumn<?, V> column, V value) {
        checkNotNull(column);
        checkNotNull(value);
        return new QueryFilter(column, value, EQUAL);
    }

    /**
     * Creates a new "greater than" filter.
     *
     * <p>NOTE: not all value types are supported for ordering comparison. See {@link Filters} for
     * details.
     *
     * @param column
     *         the entity column from which the actual value is taken
     * @param value
     *         the expected value
     * @param <V>
     *         the type of the column values
     */
    public static <V> QueryFilter gt(EntityColumn<?, V> column, V value) {
        checkNotNull(column);
        checkNotNull(value);
        checkSupportedOrderingComparisonType(value.getClass());
        return new QueryFilter(column, value, GREATER_THAN);
    }

    /**
     * Creates a new "less than" filter.
     *
     * <p>NOTE: not all value types are supported for ordering comparison. See {@link Filters} for
     * details.
     *
     * @param column
     *         the entity column from which the actual value is taken
     * @param value
     *         the expected value
     * @param <V>
     *         the type of the column values
     */
    public static <V> QueryFilter lt(EntityColumn<?, V> column, V value) {
        checkNotNull(column);
        checkNotNull(value);
        checkSupportedOrderingComparisonType(value.getClass());
        return new QueryFilter(column, value, LESS_THAN);
    }

    /**
     * Creates a new "greater than or equals" filter.
     *
     * <p>NOTE: not all value types are supported for ordering comparison. See {@link Filters} for
     * details.
     *
     * @param column
     *         the entity column from which the actual value is taken
     * @param value
     *         the expected value
     * @param <V>
     *         the type of the column values
     */
    public static <V> QueryFilter ge(EntityColumn<?, V> column, V value) {
        checkNotNull(column);
        checkNotNull(value);
        checkSupportedOrderingComparisonType(value.getClass());
        return new QueryFilter(column, value, GREATER_OR_EQUAL);
    }

    /**
     * Creates a new "less than or equals" filter.
     *
     * <p>NOTE: not all value types are supported for ordering comparison. See {@link Filters} for
     * details.
     *
     * @param column
     *         the entity column from which the actual value is taken
     * @param value
     *         the expected value
     * @param <V>
     *         the type of the column values
     */
    public static <V> QueryFilter le(EntityColumn<?, V> column, V value) {
        checkNotNull(column);
        checkNotNull(value);
        checkSupportedOrderingComparisonType(value.getClass());
        return new QueryFilter(column, value, LESS_OR_EQUAL);
    }
}
