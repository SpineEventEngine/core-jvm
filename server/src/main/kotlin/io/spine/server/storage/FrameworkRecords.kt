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

package io.spine.server.storage

import com.google.protobuf.Message
import io.spine.annotation.SPI
import io.spine.core.Event
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.ShardSessionRecord
import io.spine.server.entity.EntityStateKey

/**
 * Tells which records are framework records.
 *
 * A framework record is a record that the framework stores for its own needs and reads by
 * its columns: it queries such records by the columns, sorts them, and reads them page by page.
 * For example, it reads the events created after a given time, and compares the stored times
 * with that time exactly. So a storage must keep the format of these columns, and must not let
 * an application change how they are stored.
 *
 * The framework records are:
 *  - the [Event]s of the [event store][io.spine.server.event.EventStore] and of the
 *    [event journals][io.spine.server.entity.storage.EntityEventStorage] of entities;
 *  - the messages of the [inboxes][io.spine.server.delivery.InboxStorage];
 *  - the states of the [catch-up processes][io.spine.server.delivery.CatchUpStorage];
 *  - the sessions of the delivery shards, which
 *    a [ShardedWorkRegistry][io.spine.server.delivery.ShardedWorkRegistry] keeps;
 *  - the [state history][io.spine.server.entity.storage.EntityStateHistoryStorage] of entities.
 *
 * The state history is recognized by the type of its identifiers, [EntityStateKey]. Its
 * [source type][RecordSpec.sourceType] is the class of the entity state, which the storage
 * of the latest entity states has as well.
 *
 * The tenants of multi-tenant applications are not framework records. The framework never
 * queries the tenants by their columns, so the format of the columns needs no lock.
 */
@SPI
public object FrameworkRecords {

    private val sourceTypes: Set<Class<out Message>> = setOf(
        Event::class.java,
        InboxMessage::class.java,
        CatchUp::class.java,
        ShardSessionRecord::class.java,
    )

    /**
     * Tells whether the framework stores the records of the given specification
     * for its own needs.
     *
     * @param spec The specification of the records to check.
     */
    @JvmStatic
    public fun includes(spec: RecordSpec<*, *>): Boolean =
        isFrameworkType(spec.sourceType()) || spec.idType() == EntityStateKey::class.java

    /**
     * Tells whether all the records of the given [source type][RecordSpec.sourceType]
     * are framework records.
     *
     * A storage calls it to reject a setting of an application for such a type before
     * any specification of the records exists.
     *
     * It returns `false` for the class of an entity state: the state history shares it with
     * the records of the application. Use [includes] to tell the state history apart.
     *
     * @param sourceType The source type of the records to check.
     */
    @JvmStatic
    public fun isFrameworkType(sourceType: Class<out Message>): Boolean =
        sourceType in sourceTypes
}
