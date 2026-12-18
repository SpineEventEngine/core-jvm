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

import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Int32Value;
import io.spine.protobuf.AnyPacker;
import io.spine.query.EntityColumn;
import io.spine.test.client.TestEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.function.BiFunction;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.client.Filter.Operator.EQUAL;
import static io.spine.client.Filter.Operator.GREATER_OR_EQUAL;
import static io.spine.client.Filter.Operator.GREATER_THAN;
import static io.spine.client.Filter.Operator.LESS_OR_EQUAL;
import static io.spine.client.Filter.Operator.LESS_THAN;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;

@DisplayName("`QueryFilter` should")
@SuppressWarnings("deprecation")    // Testing the deprecated type.
class QueryFilterTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .setDefault(EntityColumn.class, TestEntity.Column.firstField())
                .testAllPublicStaticMethods(QueryFilter.class);
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("an `equals` filter")
        void eqFilter() {
            checkCreates(QueryFilter::eq, EQUAL);
        }

        @Test
        @DisplayName("a `greater than` filter")
        void gtFilter() {
            checkCreates(QueryFilter::gt, GREATER_THAN);
        }

        @Test
        @DisplayName("a `less than` filter")
        void ltFilter() {
            checkCreates(QueryFilter::lt, LESS_THAN);
        }

        @Test
        @DisplayName("a `greater than or equals` filter")
        void geFilter() {
            checkCreates(QueryFilter::ge, GREATER_OR_EQUAL);
        }

        @Test
        @DisplayName("a `less than or equals` filter")
        void leFilter() {
            checkCreates(QueryFilter::le, LESS_OR_EQUAL);
        }

        private void
        checkCreates(BiFunction<EntityColumn<?, Integer>, Integer, QueryFilter> factoryMethod,
                     Filter.Operator expectedOperator) {
            EntityColumn<?, Integer> column = TestEntity.Column.thirdField();
            var value = 42;
            var queryFilter = factoryMethod.apply(column, value);
            var filter = queryFilter.filter();

            var fieldPath = filter.getFieldPath();
            var nameCount = fieldPath.getFieldNameCount();
            assertThat(nameCount).isEqualTo(1);

            var fieldName = fieldPath.getFieldName(0);
            var columnName = column.name()
                                   .value();
            assertThat(fieldName).isEqualTo(columnName);

            assertThat(filter.getOperator()).isEqualTo(expectedOperator);

            var unpacked = AnyPacker.unpack(filter.getValue(), Int32Value.class);
            assertThat(unpacked.getValue()).isEqualTo(value);
        }
    }
}
