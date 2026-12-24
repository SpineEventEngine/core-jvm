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

import com.google.protobuf.Timestamp
import io.spine.query.RecordColumn
import io.spine.query.RecordColumns
import io.spine.server.entity.EntityRecord

/**
 * Columns stored along with an [EntityRecord] kept by [EntityStateHistoryStorage].
 *
 * The column values are derived from the entity identifier and the [version]
 * of the stored record. The column set matches that of [EntityEventColumns],
 * so the state history and the event journal of an entity are queryable by
 * the same axes. The column names follow the storage-level `snake_case`
 * convention used by the other record kinds.
 */
@RecordColumns(ofType = EntityRecord::class)
public object EntityStateHistoryColumns : HistoryColumns<EntityRecord> {

    /**
     * Stores the identifier of the entity.
     */
    override val entity_id: RecordColumn<EntityRecord, String> =
        RecordColumn.create("entity_id", String::class.java) { record ->
            record.entityId.toEntityIdValue()
        }

    /**
     * Stores the time when the recorded state became current.
     *
     * The value is the timestamp of the record [version], stamped when
     * the signal that produced this state was dispatched to the entity.
     */
    override val created: RecordColumn<EntityRecord, Timestamp> =
        RecordColumn.create("created", Timestamp::class.java) { record ->
            record.version.timestamp
        }

    /**
     * Stores the number of the entity version this state belongs to.
     */
    override val version: RecordColumn<EntityRecord, Int> =
        RecordColumn.create("version", Int::class.javaObjectType) { record ->
            record.version.number
        }
}
