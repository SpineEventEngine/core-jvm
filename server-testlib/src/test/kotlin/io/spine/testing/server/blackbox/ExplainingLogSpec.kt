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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.core.userId
import io.spine.logging.Level
import io.spine.logging.Level.Companion.DEBUG
import io.spine.logging.Level.Companion.ERROR
import io.spine.logging.Level.Companion.WARNING
import io.spine.server.app.ApplicationLog
import io.spine.server.app.RequestOfUnregisteredTenantRejected
import io.spine.server.app.TenantCheckFailed
import io.spine.test.client.users.event.UserLoggedOut
import io.spine.test.client.users.event.userLoggedOut
import io.spine.testing.server.RecordingLog
import io.spine.testing.server.RecordingLog.Record
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ExplainingLog` should")
internal class ExplainingLogSpec {

    private val destination = RecordingLog()
    private val log = ExplainingLog(destination)
    private val event = userLoggedOut { user = userId { value = "Alice" } }

    @Test
    fun `explain the records written during an action, passing all records on`() {
        log.log(WARNING) { "Before" }

        val records = log.explanationsDuring {
            log.log(WARNING) { "First" }
            log.log(WARNING) { "Second" }
        }
        log.log(WARNING) { "After" }

        records shouldContainExactly listOf("First", "Second")
        destination.records.map { it.message } shouldContainExactly
                listOf("Before", "First", "Second", "After")
    }

    @Test
    fun `pass each record on, calling its functions once`() {
        var calls = 0
        val message = { calls++; "Message" }
        val eventSource = { calls++; event }

        log.log(DEBUG, message)
        log.logEvent(WARNING, eventSource)
        log.logEvent(level = ERROR, message = message, event = eventSource)

        calls shouldBe 4
        destination.records shouldContainExactly listOf(
            Record(level = DEBUG, message = "Message", event = null),
            Record(level = WARNING, message = null, event = event),
            Record(level = ERROR, message = "Message", event = event)
        )
    }

    @Test
    fun `leave it to the other log whether to call the functions of a record`() {
        val silentLog = ExplainingLog(SilentLog)
        var calls = 0
        val message = { calls++; "Message" }
        val eventSource = { calls++; event }

        silentLog.log(DEBUG, message)
        silentLog.logEvent(WARNING, eventSource)
        silentLog.logEvent(level = ERROR, message = message, event = eventSource)
        calls shouldBe 0

        silentLog.explanationsDuring {
            silentLog.log(DEBUG, message)
            silentLog.logEvent(level = ERROR, message = message, event = eventSource)
        } shouldHaveSize 2
        calls shouldBe 3
    }

    @Test
    fun `reject an action that starts while another one runs`() {
        val records = log.explanationsDuring {
            log.log(WARNING) { "Outer" }
            val failure = shouldThrow<IllegalStateException> {
                log.explanationsDuring { log.log(WARNING) { "Inner" } }
            }
            failure.message shouldContain "another action"
            log.log(WARNING) { "Still outer" }
        }

        records shouldContainExactly listOf("Outer", "Still outer")
        log.explanationsDuring { log.log(WARNING) { "Next" } } shouldContainExactly
                listOf("Next")
    }

    @Test
    fun `print an event of a type that has no reason`() {
        val records = log.explanationsDuring {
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

        val records = log.explanationsDuring { log.logEvent(WARNING) { failed } }

        records.single().lines() shouldContainExactly listOf("Cannot check.", "No connection.")
    }

    @Test
    fun `tell the reason of rejecting a tenant`() {
        val rejected = RequestOfUnregisteredTenantRejected.newBuilder()
            .setReason("Not registered.")
            .buildPartial()

        log.explanationsDuring { log.logEvent(WARNING) { rejected } } shouldContainExactly
                listOf("Not registered.")
    }
}

/**
 * The log that writes nothing, and calls none of the functions of a record.
 */
private object SilentLog : ApplicationLog {

    override fun log(level: Level, message: () -> String) = Unit

    override fun logEvent(level: Level, event: () -> EventMessage) = Unit

    override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) = Unit
}
