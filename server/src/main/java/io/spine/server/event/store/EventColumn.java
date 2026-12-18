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

package io.spine.server.event.store;

import com.google.protobuf.Timestamp;
import io.spine.core.Event;
import io.spine.query.Columns;
import io.spine.query.RecordColumn;
import io.spine.query.RecordColumns;
import io.spine.type.TypeName;

import static io.spine.query.RecordColumn.create;

/**
 * Columns stored along with {@link Event} in {@link io.spine.server.event.EventStore EventStore}.
 */
@RecordColumns(ofType = Event.class)
@SuppressWarnings("BadImport")    // `create` looks fine in this context.
final class EventColumn {

    /**
     * Stores the Protobuf type name of the event.
     *
     * <p>For example, an Event of type {@code io.spine.test.TaskAdded} whose definition
     * is enclosed in the {@code spine.test} Protobuf package would have this column
     * equal to {@code "spine.test.TaskAdded"}.
     */
    static final RecordColumn<Event, String>
            type = create("type", String.class, (m) -> TypeName.ofEnclosed(m.getMessage())
                                                               .value());

    /**
     * Stores the time when the event was created.
     */
    @SuppressWarnings("DuplicateStringLiteralInspection")   // popular column name.
    static final RecordColumn<Event, Timestamp>
            created = create("created", Timestamp.class, (m) -> m.getContext()
                                                                 .getTimestamp());

    /**
     * Prevents this type from instantiation.
     *
     * <p>This class exists exclusively as a container of the column definitions. Thus it isn't
     * expected to be instantiated at all. See the {@link RecordColumns} docs for more details on
     * this approach.
     */
    private EventColumn() {
    }

    /**
     * Returns all the column definitions.
     */
    static Columns<Event> definitions() {
        return Columns.of(type, created);
    }
}
