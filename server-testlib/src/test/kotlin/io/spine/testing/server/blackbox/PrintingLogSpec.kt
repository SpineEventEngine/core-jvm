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

import io.spine.core.userId
import io.spine.logging.Level.Companion.ERROR
import io.spine.logging.Level.Companion.WARNING
import io.spine.test.client.users.event.userLoggedOut
import io.spine.testing.logging.LoggingTest
import io.spine.type.TypeName
import io.spine.type.toCompactJson
import java.lang.System.lineSeparator
import java.util.logging.Level
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`PrintingLog` should")
internal class PrintingLogSpec : LoggingTest(PrintingLog::class.java, Level.INFO) {

    private val event = userLoggedOut { user = userId { value = "Alice" } }
    private val printedEvent = "${TypeName.of(event)} ${event.toCompactJson()}"

    @BeforeEach
    fun interceptLog() {
        interceptLogging()
    }

    @AfterEach
    fun restoreLog() {
        restoreLogging()
    }

    @Test
    fun `write a message at the given level`() {
        PrintingLog.log(WARNING) { "Refused." }

        val record = assertLog().record()
        record.hasLevelThat().isEqualTo(Level.WARNING)
        record.hasMessageThat().isEqualTo("[Application] Refused.")
    }

    @Test
    fun `write an event as the name of its type, followed by its compact JSON form`() {
        PrintingLog.logEvent(ERROR) { event }

        val record = assertLog().record()
        record.hasLevelThat().isEqualTo(Level.SEVERE)
        record.hasMessageThat().isEqualTo("[Application] $printedEvent")
    }

    @Test
    fun `write a message and an event in two lines of one record`() {
        PrintingLog.logEvent(level = WARNING, message = { "Refused." }, event = { event })

        assertLog().record()
            .hasMessageThat()
            .isEqualTo("[Application] Refused." + lineSeparator() + printedEvent)
    }
}
