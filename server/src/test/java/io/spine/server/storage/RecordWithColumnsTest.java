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

import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import io.spine.query.RecordColumn;
import io.spine.server.storage.given.GivenStorageProject.StgProjectColumns;
import io.spine.server.storage.given.TestColumnMapping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.name;
import static io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.random_non_stored_column;
import static io.spine.server.storage.given.GivenStorageProject.messageSpec;
import static io.spine.server.storage.given.GivenStorageProject.newState;
import static io.spine.server.storage.given.GivenStorageProject.withCols;
import static io.spine.server.storage.given.GivenStorageProject.withNoCols;
import static io.spine.server.storage.given.TestColumnMapping.CONVERTED_STRING;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`RecordWithColumns` should")
class RecordWithColumnsTest {

    @Test
    @DisplayName("not accept `null`s in static API")
    void rejectNullInCtor() {
        new NullPointerTester()
                .setDefault(RecordSpec.class, messageSpec())
                .testAllPublicStaticMethods(RecordWithColumns.class);
    }

    @Test
    @DisplayName("support record equality")
    void supportEquality() {
        var record = newState();
        var noFields = withNoCols(record);
        var withColsBySpec = withCols(record);
        var withColsByIdAndSpec = RecordWithColumns.create(record.getId(), record, messageSpec());
        new EqualsTester()
                .addEqualityGroup(noFields)
                .addEqualityGroup(withColsBySpec, withColsByIdAndSpec)
                .testEquals();
    }

    @Test
    @DisplayName("throw `ISE` on attempt to get value by non-existent name")
    void throwOnNonExistentColumn() {
        var record = withCols();
        assertThrows(IllegalStateException.class,
                     () -> record.columnValue(random_non_stored_column.name()));
    }

    @Nested
    @DisplayName("return")
    class Return {

        @Test
        @DisplayName("empty names collection if no storage fields are set")
        void emptyCols() {
            var record = withCols();
            assertThat(record.hasColumns()).isFalse();

            var names = record.columnNames();
            assertThat(names.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("a column value with the column mapping applied")
        void applyingColumnMapping() {
            var original = newState();
            var withColumns = withCols(original);
            var actual = withColumns.columnValue(name.name(), new TestColumnMapping());

            assertThat(actual)
                    .isEqualTo(CONVERTED_STRING);
        }

        @Test
        @DisplayName("original record")
        void record() {
            var original = newState();
            var record = withCols(original);
            assertThat(record.record())
                    .isEqualTo(original);
        }

        @Test
        @DisplayName("columns and their values")
        void columnValues() {
            var original = newState();
            var record = withCols(original);

            var expectedColumns = StgProjectColumns.definitions();
            var expectedNames = expectedColumns.stream()
                    .map(RecordColumn::name)
                    .collect(toImmutableSet());
            assertThat(record.columnNames())
                    .isEqualTo(expectedNames);

            for (var column : expectedColumns) {
                var expected = column.valueIn(original);
                var actual = record.columnValue(column.name());
                assertThat(actual).
                        isEqualTo(expected);
            }
        }
    }
}
