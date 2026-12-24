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

package io.spine.server.event.model

import io.spine.base.CommandMessage
import io.spine.base.RejectionMessage
import io.spine.core.Command
import io.spine.core.CommandContext
import io.spine.core.Event
import io.spine.core.EventContext
import io.spine.core.EventId
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.server.type.SignalEnvelope

/**
 * The holder of a rejection `Event` that provides convenient access to its properties.
 */
internal class RejectionEnvelope(delegate: EventEnvelope) :
    SignalEnvelope<EventId, Event, EventContext> by delegate {

    private val delegate: EventEnvelope

    /** Ensures the passed delegate contains a rejection. */
    init {
        require(delegate.isRejection) { "`EventEnvelope` must contain a rejection." }
        this.delegate = delegate
    }

    override fun message(): RejectionMessage = delegate.message() as RejectionMessage

    /** Obtains the rejection message. */
    fun rejectionMessage(): RejectionMessage = message()

    override fun messageClass(): EventClass {
        val eventClass = delegate.messageClass()

        @Suppress("UNCHECKED_CAST") // Ensured by the type of delegate.
        val value = eventClass.value() as Class<out RejectionMessage>
        return EventClass.from(value)
    }

    /** Obtains the command that caused the rejection.  */
    private fun command(): Command = context().rejection.command

    /** Obtains the message of the command that caused the rejection.  */
    fun commandMessage(): CommandMessage = command().enclosedMessage()

    /** Obtains the context of the rejected command.  */
    fun commandContext(): CommandContext = command().context()
}
