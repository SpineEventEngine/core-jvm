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
import com.google.protobuf.Any;
import io.spine.base.FieldPath;
import io.spine.test.client.ClProjectCreated;
import io.spine.test.client.TestEntity;
import io.spine.test.client.TestEntityName;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`FilterMixin` should")
class FilterMixinTest {

    private static final TypeName TEST_ENTITY_TYPE = TypeName.of(TestEntity.class);
    private static final TypeName PROJECT_CREATED_TYPE = TypeName.of(ClProjectCreated.class);

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        var filter = Filters.eq("first_field", "column value");
        new NullPointerTester()
                .setDefault(FieldPath.class, FieldPath.getDefaultInstance())
                .setDefault(TypeName.class, TypeName.of(Any.class))
                .testAllPublicInstanceMethods(filter);
    }

    @Test
    @DisplayName("check the filter can be applied to the given target")
    void validateFilter() {
        var filter = Filters.eq("first_field", "some entity column value");
        filter.checkCanApplyTo(testEntityTarget());
    }

    @Test
    @DisplayName("consider the filter targeting a nested field of an event message valid")
    void validateFilterWithNested() {
        var filter = Filters.eq("name.value", "a project name");
        filter.checkCanApplyTo(createProjectTarget());
    }

    @Nested
    @DisplayName("deem the filter non-applicable to the given target")
    class CheckInvalid {

        @Test
        @DisplayName("when the field is not present in the target type")
        void whenFieldNotPresent() {
            var filter = Filters.eq("non_existing_field", "some entity column value");
            assertNotApplies(filter, testEntityTarget());
        }

        @Nested
        @DisplayName("when the filter is targeting entity state")
        class TargetingEntityState {

            @Test
            @DisplayName("and the target field is not top-level")
            void whenFieldNotTopLevel() {
                var filter = Filters.eq("name.value", "a test entity name");
                assertNotApplies(filter, testEntityTarget());
            }

            @Test
            @DisplayName("and the target field is not an entity column")
            void whenFieldIsNotColumn() {
                var name = TestEntityName.newBuilder()
                        .setValue("the entity name")
                        .build();
                var filter = Filters.eq("name", name);
                assertNotApplies(filter, testEntityTarget());
            }
        }

        void assertNotApplies(Filter filter, Target target) {
            assertThrows(IllegalStateException.class,
                         () -> filter.checkCanApplyTo(target));
        }
    }

    /**
     * Returns a target enclosing the {@link TestEntity} type.
     */
    private static Target testEntityTarget() {
        var target = Target.newBuilder()
                .setType(TEST_ENTITY_TYPE.value())
                .setIncludeAll(true)
                .build();
        return target;
    }

    /**
     * Returns a target enclosing the {@link ClCreateProject} type.
     */
    private static Target createProjectTarget() {
        var target = Target.newBuilder()
                .setType(PROJECT_CREATED_TYPE.value())
                .setIncludeAll(true)
                .build();
        return target;
    }
}
