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

package io.spine.server.entity.storage

import com.google.protobuf.Message
import com.google.protobuf.Timestamp
import io.spine.query.Columns
import io.spine.query.RecordColumn

/**
 * The columns every per-entity history exposes.
 *
 * A [HistoryStorage] manages a history and queries it efficiently through
 * these columns.
 *
 * @param M The type of the stored history items.
 * @see EntityEventColumns
 * @see EntityStateHistoryColumns
 */
public interface HistoryColumns<M : Message> {

    /**
     * The column with the identifier of the entity in the compact JSON form.
     *
     * The type of the identifier is not stored, because a history storage serves
     * one entity class, and all the identifiers in it are of the same type.
     *
     * A message identifier is converted to JSON directly. An identifier of another type is
     * converted as the Protobuf message wrapping it, such as `StringValue` or `Int64Value`.
     * So the value of a `String` identifier includes the quotes.
     *
     * The JSON contains the names of the fields of the identifier. So renaming a field
     * makes the history stored before that impossible to find by the identifier.
     */
    @Suppress(
        "VariableNaming",
        "PropertyName"
        /* Named after the column, per the `RecordColumns` contract. */
    )
    public val entity_id: RecordColumn<M, String>

    /**
     * The column with the time the item was created.
     */
    public val created: RecordColumn<M, Timestamp>

    /**
     * The column with the number of the entity version the item belongs to.
     */
    public val version: RecordColumn<M, Int>

    /**
     * Returns all the column definitions.
     */
    public fun definitions(): Columns<M> = Columns.of(entity_id, created, version)
}
