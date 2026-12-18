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

import io.spine.test.client.TestEntity;
import io.spine.test.queries.ProjectId;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static io.spine.client.CompositeFilter.CompositeOperator.ALL;
import static java.util.Arrays.stream;
import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`TargetMixin` should")
class TargetMixinTest {

    private static final TypeName TEST_ENTITY_TYPE = TypeName.of(TestEntity.class);
    private static final TypeName PROJECT_ID_TYPE = TypeName.of(ProjectId.class);

    @Nested
    @DisplayName("validate the target")
    class ValidateTarget {

        @Test
        @DisplayName("which is valid")
        void valid() {
            var filter = Filters.eq("first_field", "some str");
            var target = target(TEST_ENTITY_TYPE, filter);
            target.checkValid();
        }

        @Test
        @DisplayName("which has invalid type")
        void withInvalidType() {
            var filter = Filters.eq("second_field", false);
            var target = target(PROJECT_ID_TYPE, filter);
            assertInvalid(target);
        }

        @Test
        @DisplayName("which has invalid filters")
        void withInvalidFilters() {
            var filter = Filters.eq("non_existent_field", false);
            var target = target(TEST_ENTITY_TYPE, filter);
            assertInvalid(target);
        }

        private void assertInvalid(Target target) {
            assertThrows(IllegalStateException.class, target::checkValid);
        }
    }

    private static Target target(TypeName type, Filter... filters) {
        var compositeFilters = stream(filters)
                .map(TargetMixinTest::compositeFilter)
                .collect(toSet());
        var targetFilters = TargetFilters.newBuilder()
                .addAllFilter(compositeFilters)
                .build();
        var result = Target.newBuilder()
                .setType(type.value())
                .setFilters(targetFilters)
                .build();
        return result;
    }

    private static CompositeFilter compositeFilter(Filter filter) {
        var result = CompositeFilter.newBuilder()
                .setOperator(ALL)
                .addFilter(filter)
                .build();
        return result;
    }
}
