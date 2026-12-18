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

package io.spine.server.projection;

import io.spine.client.ArchivedColumn;
import io.spine.client.DeletedColumn;
import io.spine.client.VersionColumn;
import io.spine.query.ColumnName;
import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.storage.SpecScanner;
import io.spine.server.projection.given.SavingProjection;
import io.spine.server.storage.RecordSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

@DisplayName("`Projection` should have columns")
class ProjectionColumnTest {

    private static final RecordSpec<String, EntityRecord> recordSpec =
            SpecScanner.scan(SavingProjection.class);

    @Test
    @DisplayName("`version`")
    void version() {
        assertHasColumn(VersionColumn.instance().name());
    }

    @Test
    @DisplayName("`archived` and `deleted`")
    void lifecycleColumns() {
        assertHasColumn(ArchivedColumn.instance().name());
        assertHasColumn(DeletedColumn.instance().name());
    }

    private static void assertHasColumn(ColumnName columnName) {
        var result = recordSpec.findColumn(columnName);
        assertThat(result).isPresent();
    }
}
