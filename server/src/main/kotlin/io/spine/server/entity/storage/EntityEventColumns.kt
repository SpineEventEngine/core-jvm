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
import io.spine.core.Event
import io.spine.query.RecordColumn
import io.spine.query.RecordColumns

/**
 * Columns stored along with an [Event] journaled by [EntityEventStorage].
 *
 * The column values are derived from the event context. The column names follow
 * the storage-level `snake_case` convention used by the other record kinds.
 */
@RecordColumns(ofType = Event::class)
public object EntityEventColumns : HistoryColumns<Event> {

    /**
     * Stores the identifier of the entity which emitted the event.
     */
    override val entity_id: RecordColumn<Event, String> =
        RecordColumn.create("entity_id", String::class.java) { event ->
            event.context.producerId.toEntityIdValue()
        }

    /**
     * Stores the time when the event was created.
     */
    override val created: RecordColumn<Event, Timestamp> =
        RecordColumn.create("created", Timestamp::class.java) { event ->
            event.context.timestamp
        }

    /**
     * Stores the version of the event.
     */
    override val version: RecordColumn<Event, Int> =
        RecordColumn.create("version", Int::class.javaObjectType) { event ->
            event.context.version.number
        }
}
