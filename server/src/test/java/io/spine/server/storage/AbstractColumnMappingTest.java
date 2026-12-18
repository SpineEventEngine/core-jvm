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

import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Timestamp;
import io.spine.base.Time;
import io.spine.server.storage.given.TestColumnMapping;
import io.spine.test.entity.TaskView;
import io.spine.test.entity.TaskViewId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.storage.given.TestColumnMapping.CONVERTED_MESSAGE;
import static io.spine.server.storage.given.TestColumnMapping.CONVERTED_STRING;
import static io.spine.server.storage.given.TestColumnMapping.NULL_VALUE;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`AbstractColumnMapping` should")
class AbstractColumnMappingTest {

    private final ColumnMapping<String> mapping = new TestColumnMapping();

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicInstanceMethods(mapping);
    }

    @Test
    @DisplayName("obtain a column type mapping for the given proto type")
    void obtainForType() {
        ColumnTypeMapping<?, ? extends String> rule = mapping.of(String.class);
        var result = rule.applyTo("some-string");
        assertThat(result).isEqualTo(CONVERTED_STRING);
    }

    @Test
    @DisplayName("obtain a column type mapping of a supertype")
    void obtainForSupertype() {
        var timestamp = Time.currentTime();
        ColumnTypeMapping<?, ? extends String> rule = mapping.of(Timestamp.class);
        var result = rule.applyTo(timestamp);
        assertThat(result).isEqualTo(CONVERTED_MESSAGE);
    }

    @Test
    @DisplayName("obtain a mapping for `null`")
    void obtainForNull() {
        var rule = mapping.ofNull();
        var result = rule.apply(null);
        assertThat(result).isEqualTo(NULL_VALUE);
    }

    @SuppressWarnings({"CheckReturnValue", "ResultOfMethodCallIgnored"})
    // Called to throw exception.
    @Test
    @DisplayName("throw an `IAE` when the type is not found")
    void throwOnUnknownType() {
        assertThrows(IllegalArgumentException.class,
                     () -> mapping.of(AbstractColumnMappingTest.class));
    }

    @Test
    @DisplayName("allow to setup custom mapping in the derived classes")
    void allowToSetupCustomMapping() {
        var taskView = taskView();
        ColumnTypeMapping<?, ? extends String> rule = mapping.of(TaskView.class);
        var result = rule.applyTo(taskView);
        assertThat(result).isEqualTo(taskView.getName());
    }

    @Test
    @DisplayName("consider supertypes when obtaining custom mapping")
    void obtainCustomForSupertype() {
        var id = taskViewId();
        ColumnTypeMapping<?, ? extends String> rule = mapping.of(TaskViewId.class);
        var result = rule.applyTo(id);
        assertThat(result).isEqualTo(String.valueOf(id.getId()));
    }

    private static TaskView taskView() {
        return TaskView.newBuilder()
                .setId(taskViewId())
                .build();
    }

    private static TaskViewId taskViewId() {
        return TaskViewId.newBuilder()
                .setId(42)
                .build();
    }
}
