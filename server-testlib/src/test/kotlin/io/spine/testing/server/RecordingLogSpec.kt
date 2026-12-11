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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.spine.core.userId
import io.spine.logging.Level.Companion.DEBUG
import io.spine.logging.Level.Companion.ERROR
import io.spine.logging.Level.Companion.WARNING
import io.spine.test.client.users.event.userLoggedIn
import io.spine.test.client.users.event.userLoggedOut
import io.spine.testing.server.RecordingLog.Record
import java.util.stream.IntStream
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`RecordingLog` should")
internal class RecordingLogSpec {

    private val log = RecordingLog()
    private val loggedIn = userLoggedIn { user = userId { value = "Alice" } }
    private val loggedOut = userLoggedOut { user = userId { value = "Alice" } }

    @Test
    fun `have no records when created`() {
        log.records.shouldBeEmpty()
        log.events.shouldBeEmpty()
    }

    @Test
    fun `keep the records in the order of writing`() {
        writeAll()

        log.records shouldContainExactly listOf(
            Record(level = DEBUG, message = "Text", event = null),
            Record(level = WARNING, message = null, event = loggedIn),
            Record(level = ERROR, message = "Text of the event", event = loggedOut)
        )
    }

    @Test
    fun `provide the events, skipping the records without one`() {
        writeAll()

        log.events shouldContainExactly listOf(loggedIn, loggedOut)
    }

    @Test
    fun `not change the obtained records when writing new ones`() {
        log.log(DEBUG) { "First" }
        val obtained = log.records

        log.log(DEBUG) { "Second" }

        obtained shouldHaveSize 1
        log.records shouldHaveSize 2
    }

    @Test
    fun `keep every record written concurrently`() {
        val count = 10_000

        IntStream.range(0, count)
            .parallel()
            .forEach { log.log(DEBUG) { "Record $it" } }

        log.records shouldHaveSize count
    }

    /**
     * Writes a record of each kind.
     */
    private fun writeAll() {
        log.log(DEBUG) { "Text" }
        log.logEvent(WARNING) { loggedIn }
        log.logEvent(level = ERROR, message = { "Text of the event" }, event = { loggedOut })
    }
}
