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

import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.logging.Level
import io.spine.logging.LoggingDomain
import io.spine.logging.LoggingFactory.loggerFor
import io.spine.server.app.AppQueryExecutionFailed
import io.spine.server.app.ApplicationLog
import io.spine.server.app.RequestOfUnregisteredTenantRejected
import io.spine.server.app.TenantCheckFailed
import io.spine.server.app.UnsupportedRequestRejected
import io.spine.testing.server.RecordingLog
import io.spine.testing.server.RecordingLog.Record
import io.spine.type.TypeName
import io.spine.type.toCompactJson
import java.lang.System.lineSeparator
import java.util.concurrent.atomic.AtomicReference

/**
 * The log of an application under test, which passes its records on to another log.
 *
 * While an action runs, the log also keeps the records, to explain them to a developer who
 * reads the failure of a test. It keeps no records at other times, and then passes on
 * the functions of each record as they are, leaving it to the other log whether to call them.
 *
 * Only one action at a time can run with the log keeping its records.
 *
 * @param destination The log that writes the records.
 */
internal class ExplainingLog(private val destination: ApplicationLog) : ApplicationLog {

    /**
     * Keeps the records while an action runs, or holds `null` if no action runs.
     */
    private val recording = AtomicReference<RecordingLog?>(null)

    /**
     * Runs the given action, and obtains the explanations of the records written meanwhile.
     *
     * @throws IllegalStateException If another action runs with the log keeping its records.
     */
    fun explanationsDuring(action: () -> Unit): List<String> {
        val records = RecordingLog()
        check(recording.compareAndSet(null, records)) {
            "The log already keeps the records of another action." +
                    " Only one action at a time can run with the log keeping its records."
        }
        try {
            action()
        } finally {
            recording.set(null)
        }
        return records.records.map { it.explanation() }
    }

    override fun log(level: Level, message: () -> String) {
        val records = recording.get()
        if (records == null) {
            destination.log(level, message)
            return
        }
        val text = message()
        records.log(level) { text }
        destination.log(level) { text }
    }

    override fun logEvent(level: Level, event: () -> EventMessage) {
        val records = recording.get()
        if (records == null) {
            destination.logEvent(level, event)
            return
        }
        val recorded = event()
        records.logEvent(level) { recorded }
        destination.logEvent(level) { recorded }
    }

    override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) {
        val records = recording.get()
        if (records == null) {
            destination.logEvent(level = level, message = message, event = event)
            return
        }
        val text = message()
        val recorded = event()
        records.logEvent(level = level, message = { text }, event = { recorded })
        destination.logEvent(level = level, message = { text }, event = { recorded })
    }
}

/**
 * The log that writes with Spine Logging, for an application under test whose builder
 * has no log.
 */
@LoggingDomain("Application")
internal object PrintingLog : ApplicationLog {

    private val logger = loggerFor(PrintingLog::class)

    override fun log(level: Level, message: () -> String) {
        logger.at(level).log(message)
    }

    override fun logEvent(level: Level, event: () -> EventMessage) {
        logger.at(level).log { event().printed() }
    }

    override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) {
        logger.at(level).log { message() + lineSeparator() + event().printed() }
    }
}

/**
 * Joins the message of this record, if any, with the explanation of its event, if any.
 */
private fun Record.explanation(): String =
    listOfNotNull(message, event?.explanation()).joinToString(lineSeparator())

/**
 * Tells a developer who reads the failure of a test what this event of the log means.
 */
private fun EventMessage.explanation(): String = when (this) {
    is AppQueryExecutionFailed -> reason + lineSeparator() + error.details()
    is TenantCheckFailed -> reason + lineSeparator() + error.details()
    is RequestOfUnregisteredTenantRejected -> reason
    is UnsupportedRequestRejected -> reason
    else -> printed()
}

/**
 * Obtains the stack trace of this error, or its message if there is no stack trace.
 */
private fun Error.details(): String = stacktrace.ifBlank { message }

/**
 * Prints the name of the type of this event, followed by its compact JSON form.
 */
private fun EventMessage.printed(): String = "${TypeName.of(this)} ${toCompactJson()}"
