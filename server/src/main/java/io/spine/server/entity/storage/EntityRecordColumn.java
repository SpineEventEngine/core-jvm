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
import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.client.ArchivedColumn;
import io.spine.client.DeletedColumn;
import io.spine.client.VersionColumn;
import io.spine.core.Version;
import io.spine.query.Column;
import io.spine.query.ColumnName;
import io.spine.query.RecordColumn;
import io.spine.query.RecordColumns;
import io.spine.server.entity.EntityRecord;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableSet.toImmutableSet;

/**
 * Defines the columns to store along with the {@link EntityRecord}.
 *
 * <p>Includes the columns for the {@code Entity} lifecycle and version.
 *
 * <p>Primary usage scenario of the definitions is a low-level querying of records
 * of {@code Entity} states.
 *
 * @implNote The columns are defined on top of the column types declared as a part of
 *         client-side query language. Since {@code Entity} and {@code EntityRecord} types
 *         are not available on the client, the enumeration of columns declared here is,
 *         in some way, a wiring between a generic declaration of the column
 *         (e.g. {@link ArchivedColumn}) and its {@code EntityRecord}-based counterpart
 *         (i.e. {@link EntityRecordColumn#archived EntityRecordColumn.archived}).
 */
@Internal
@RecordColumns(ofType = EntityRecord.class)
public final class EntityRecordColumn {

    /**
     * An {@link ArchivedColumn} that uses {@link EntityRecord} as a source for its values.
     */
    public static final RecordColumn<EntityRecord, Boolean> archived =
            AsEntityRecordColumn.apply(ArchivedColumn.instance(),
                                       Boolean.class,
                                       EntityRecord::isArchived);

    /**
     * A {@link DeletedColumn} that uses {@link EntityRecord} as a source for its values.
     */
    public static final RecordColumn<EntityRecord, Boolean> deleted =
            AsEntityRecordColumn.apply(DeletedColumn.instance(),
                                       Boolean.class,
                                       EntityRecord::isDeleted);

    /**
     * A {@link VersionColumn} that uses {@link EntityRecord} as a source for its values.
     */
    public static final RecordColumn<EntityRecord, Version> version =
            AsEntityRecordColumn.apply(VersionColumn.instance(),
                                       Version.class,
                                       EntityRecord::getVersion);

    /**
     * Set of all columns declared for {@code EntityRecord}.
     *
     * <p>Serves as a performance improvement to avoid creating extra collections.
     */
    private static final ImmutableSet<RecordColumn<EntityRecord, ?>> all =
            ImmutableSet.of(archived, deleted, version);

    /**
     * Prevents instantiation of this column holder type.
     */
    private EntityRecordColumn() {
    }

    /**
     * Returns the names of all columns defined for storing of {@link EntityRecord}.
     */
    @VisibleForTesting
    public static ImmutableSet<ColumnName> names() {
        return all.stream()
                  .map(Column::name)
                  .collect(toImmutableSet());
    }

    /**
     * Tells whether the passed column is either {@linkplain ArchivedColumn archived}
     * or {@linkplain DeletedColumn deleted}.
     */
    static boolean isLifecycleColumn(Column<?, ?> column) {
        checkNotNull(column);
        var name = column.name();
        return name.equals(archived.name()) || name.equals(deleted.name());
    }
}
