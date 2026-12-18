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

@file:JvmName("RejectionFactory")

package io.spine.server.event

import com.google.common.base.Throwables
import com.google.protobuf.Any
import io.spine.base.Identifier
import io.spine.base.RejectionThrowable
import io.spine.core.Command
import io.spine.core.Event
import io.spine.core.EventContext
import io.spine.core.rejectionEventContext
import io.spine.type.sourceName

/**
 * A placeholder to be used when a producer of a rejection is not available.
 */
private val unknownProducer: Any = Identifier.pack("Unknown")

/**
 * Creates a rejection event for the passed command and the throwable.
 *
 * If the ID of the actor generating the rejection was not [set][RejectionThrowable.initProducer]
 * in the rejection, a placeholder with the string `"Unknown"` will be used as the producer ID.
 *
 * @param command The command to be rejected.
 * @param throwable The reason for the command to be rejected, must implement [RejectionThrowable],
 *   or have its cause implementing this interface.
 * @throws IllegalArgumentException if neither the passed throwable nor its cause
 *   implements [RejectionThrowable].
 */
public fun reject(command: Command, throwable: Throwable): Event {
    val rt = unwrap(throwable)
    val factory = RFactory(command, rt)
    return factory.createRejection()
}

/**
 * Extracts a `RejectionThrowable` from the passed instance.
 */
private fun unwrap(throwable: Throwable): RejectionThrowable {
    if (throwable is RejectionThrowable) {
        return throwable
    }
    val cause = Throwables.getRootCause(throwable)
    require(cause is RejectionThrowable) {
        "The cause of `${throwable}` has the type `${cause.javaClass.sourceName()}`." +
                " Expected: `${RejectionThrowable::class.java.sourceName()}`."
    }
    return cause
}

/**
 * The factory for producing rejection events.
 */
private class RFactory(val command: Command, val throwable: RejectionThrowable) :
    EventFactoryBase(
        EventOrigin.from(command.asMessageOrigin()),
        throwable.producerId().orElse(unknownProducer)
    ) {

    /**
     * Creates a rejection event that does not have version information.
     */
    fun createRejection(): Event {
        val msg = throwable.messageThrown()
        val ctx = createContext()
        return assemble(msg, ctx)
    }

    /**
     * Creates an event context holding a rejection context.
     */
    private fun createContext(): EventContext =
        newContext(null).apply {
            rejection = rejectionEventContext {
                command = this@RFactory.command
                stacktrace = throwable.stackTraceToString()
            }
        }.build()
}
