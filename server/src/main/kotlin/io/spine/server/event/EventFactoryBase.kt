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

package io.spine.server.event

import com.google.protobuf.Any
import io.spine.base.EventMessage
import io.spine.core.Event
import io.spine.core.EventContext
import io.spine.core.Events
import io.spine.core.Version
import io.spine.protobuf.AnyPacker.pack
import io.spine.validation.checkValid

/**
 * Base class for event factories.
 */
internal open class EventFactoryBase protected constructor(
    val origin: EventOrigin,
    val producerId: Any
) {
    /**
     * Creates a new event context with an optionally passed version of the entity
     * that produced the event.
     */
    protected fun createContext(version: Version?): EventContext =
        newContext(version).build()

    /**
     * Creates a builder for a new context of the event with an optionally set
     * version of an entity that is generating the event.
     */
    protected fun newContext(version: Version?): EventContext.Builder {
        val builder =
            origin.contextBuilder()
                  .setProducerId(producerId)
        if (version != null) {
            builder.version = version
        }
        return builder
    }

    /**
     * Creates a new `Event` instance.
     */
    protected fun assemble(message: EventMessage, context: EventContext): Event {
        message.checkValid()
        val eventId = Events.generateId()
        val packed = pack(message)
        return with(Event.newBuilder()) {
            id = eventId
            this.message = packed
            this.context = context
            build()
        }
    }
}
