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

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Int32Value;
import com.google.protobuf.Int64Value;
import com.google.protobuf.StringValue;
import io.spine.test.client.TestEntity;
import io.spine.test.queries.TaskId;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static io.spine.client.Targets.acceptingOnly;
import static io.spine.client.Targets.allOf;
import static io.spine.client.Targets.someOf;
import static io.spine.client.given.TargetsTestEnv.newTaskId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`Targets` utility should")
class TargetsTest extends UtilityClassTest<Targets> {

    TargetsTest() {
        super(Targets.class);
    }

    @Nested
    @DisplayName("compose `Target`")
    class Compose {

        @Test
        @DisplayName("for all of type")
        void allOfType() {
            var target = allOf(TestEntity.class);

            assertType(target);
        }

        private void assertType(Target target) {
            assertEquals("spine.test.queries.TestEntity", target.getType());
        }

        @Test
        @DisplayName("with `Message` IDs")
        void withMessageIds() {
            var taskId = newTaskId();
            var target = someOf(TestEntity.class, ImmutableSet.of(taskId));

            assertType(target);

            var expected = acceptingOnly(taskId);
            assertEquals(expected, target.getFilters());
        }

        @Test
        @DisplayName("with `String` IDs")
        void withStringIds() {
            var firstId = "a";
            var secondId = "b";
            var thirdId = "c";

            var target = someOf(TestEntity.class, ImmutableSet.of(firstId, secondId, thirdId));

            assertType(target);

            var expected = acceptingOnly(StringValue.of(firstId),
                                         StringValue.of(secondId),
                                         StringValue.of(thirdId));
            assertEquals(expected, target.getFilters());
        }

        @Test
        @DisplayName("with `Integer` IDs")
        void withIntIds() {
            var firstId = 1;
            var secondId = 2;
            var thirdId = 3;

            var target = someOf(TestEntity.class, ImmutableSet.of(firstId, secondId, thirdId));

            assertType(target);

            var expected = acceptingOnly(Int32Value.of(firstId),
                                         Int32Value.of(secondId),
                                         Int32Value.of(thirdId));
            assertEquals(expected, target.getFilters());
        }

        @Test
        @DisplayName("with `Long` IDs")
        void withLongIds() {
            var firstId = 1L;
            var secondId = 2L;
            var thirdId = 3L;

            var target = someOf(TestEntity.class, ImmutableSet.of(firstId, secondId, thirdId));

            assertType(target);

            var expected = acceptingOnly(Int64Value.of(firstId),
                                         Int64Value.of(secondId),
                                         Int64Value.of(thirdId));
            assertEquals(expected, target.getFilters());
        }
    }

    @Test
    @DisplayName("throw `IAE` for unsupported IDs")
    void throwIaeForUnsupportedIds() {
        assertThrows(IllegalArgumentException.class,
                     () -> someOf(TaskId.class, ImmutableSet.of(new Object())));
    }
}
