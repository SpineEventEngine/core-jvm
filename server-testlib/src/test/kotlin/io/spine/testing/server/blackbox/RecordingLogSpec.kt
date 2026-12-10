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

package io.spine.testing.server.blackbox

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.core.userId
import io.spine.logging.Level
import io.spine.logging.Level.Companion.WARNING
import io.spine.server.app.ApplicationLog
import io.spine.server.app.RequestOfUnregisteredTenantRejected
import io.spine.server.app.TenantCheckFailed
import io.spine.test.client.users.event.UserLoggedOut
import io.spine.test.client.users.event.userLoggedOut
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`RecordingLog` should")
internal class RecordingLogSpec {

    private val destination = TextLog()
    private val log = RecordingLog(destination)
    private val event = userLoggedOut { user = userId { value = "Alice" } }

    @Test
    fun `keep the texts written during an action`() {
        log.log(WARNING) { "Before" }

        val records = log.recordsDuring {
            log.log(WARNING) { "First" }
            log.log(WARNING) { "Second" }
        }
        log.log(WARNING) { "After" }

        records shouldContainExactly listOf("First", "Second")
    }

    @Test
    fun `pass each record on, calling its functions once`() {
        var calls = 0
        val message = { calls++; "Message" }
        val eventSource = { calls++; event }

        log.log(WARNING, message)
        log.logEvent(WARNING, eventSource)
        log.logEvent(level = WARNING, message = message, event = eventSource)

        calls shouldBe 4
        destination.records shouldContainExactly listOf(
            "Message" to null,
            null to event,
            "Message" to event
        )
    }

    @Test
    fun `print an event of a type that has no reason`() {
        val records = log.recordsDuring {
            log.logEvent(level = WARNING, message = { "Message" }, event = { event })
        }

        records shouldHaveSize 1
        records.single() shouldStartWith "Message"
        records.single() shouldContain UserLoggedOut.getDescriptor().fullName
        records.single() shouldContain "Alice"
    }

    @Test
    fun `tell the reason, and the error of a failed check of a tenant`() {
        val failed = TenantCheckFailed.newBuilder()
            .setReason("Cannot check.")
            .setError(Error.newBuilder().setMessage("No connection.").buildPartial())
            .buildPartial()

        val records = log.recordsDuring { log.logEvent(WARNING) { failed } }

        records.single().lines() shouldContainExactly listOf("Cannot check.", "No connection.")
    }

    @Test
    fun `tell the reason of rejecting a tenant`() {
        val rejected = RequestOfUnregisteredTenantRejected.newBuilder()
            .setReason("Not registered.")
            .buildPartial()

        log.recordsDuring { log.logEvent(WARNING) { rejected } } shouldContainExactly
                listOf("Not registered.")
    }

    /**
     * Keeps the messages and the events of its records.
     */
    private class TextLog : ApplicationLog {

        val records = mutableListOf<Pair<String?, EventMessage?>>()

        override fun log(level: Level, message: () -> String) {
            records.add(message() to null)
        }

        override fun logEvent(level: Level, event: () -> EventMessage) {
            records.add(null to event())
        }

        override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) {
            records.add(message() to event())
        }
    }
}
