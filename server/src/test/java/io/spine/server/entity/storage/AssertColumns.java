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

import com.google.common.collect.ImmutableSet;
import io.spine.client.ArchivedColumn;
import io.spine.client.DeletedColumn;
import io.spine.client.VersionColumn;
import io.spine.query.Column;
import io.spine.query.ColumnName;
import io.spine.query.EntityColumn;
import io.spine.server.entity.EntityRecord;
import io.spine.server.storage.RecordSpec;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static com.google.common.truth.Truth.assertThat;

/**
 * An assertion utility for {@link EntityColumn} tests.
 */
final class AssertColumns {

    /**
     * Prevents this utility from instantiating.
     */
    private AssertColumns() {
    }

    static void assertContains(Iterable<? extends Column<?, ?>> columns, String columnName) {
        var expectedName = ColumnName.of(columnName);
        var contains = false;
        for (Column<?, ?> column : columns) {
            contains = contains || column.name().equals(expectedName);
        }
        assertThat(contains).isTrue();
    }

    static void assertHasLifecycleColumns(RecordSpec<?, EntityRecord> spec) {
        var columns = spec.columns();
        var names = columns.stream()
                .map(Column::name)
                .collect(toImmutableSet());

        assertThat(names).containsAtLeastElementsIn(
                ImmutableSet.of(
                        ArchivedColumn.instance().name(),
                        DeletedColumn.instance().name(),
                        VersionColumn.instance().name()
                )
        );
    }
}
