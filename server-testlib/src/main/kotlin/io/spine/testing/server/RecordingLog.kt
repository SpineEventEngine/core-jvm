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

package io.spine.testing.server

import io.spine.base.EventMessage
import io.spine.logging.Level
import io.spine.server.app.ApplicationLog
import java.util.Collections.synchronizedList

/**
 * An [ApplicationLog] that keeps its records in memory, so that a test can check them.
 *
 * ```kotlin
 * val log = RecordingLog()
 * val application = testApplication {
 *     applicationLog = log
 *     add(singleTenantContext("Users") { add(UserRepository()) })
 * }
 * // Send a request that no context of the application serves.
 * log.events.single().shouldBeInstanceOf<UnsupportedRequestRejected>()
 * ```
 *
 * The log keeps the records of all levels, and prints none of them. It is thread-safe.
 */
public class RecordingLog : ApplicationLog {

    private val recorded = synchronizedList(mutableListOf<Record>())

    /**
     * The records written so far, in the order of writing.
     *
     * The obtained list does not change when the log gets new records.
     */
    public val records: List<Record>
        get() = synchronized(recorded) { recorded.toList() }

    /**
     * The events of the records written so far, in the order of writing.
     *
     * The records that have no event are skipped.
     */
    public val events: List<EventMessage>
        get() = records.mapNotNull { it.event }

    override fun log(level: Level, message: () -> String) {
        recorded.add(Record(level = level, message = message(), event = null))
    }

    override fun logEvent(level: Level, event: () -> EventMessage) {
        recorded.add(Record(level = level, message = null, event = event()))
    }

    override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) {
        recorded.add(Record(level = level, message = message(), event = event()))
    }

    /**
     * A record of the log, which has a message, an event, or both.
     *
     * @property level The level of the record.
     * @property message The message of the record, or `null` if the record has none.
     * @property event The event of the record, or `null` if the record has none.
     */
    public data class Record(
        public val level: Level,
        public val message: String?,
        public val event: EventMessage?
    )
}
