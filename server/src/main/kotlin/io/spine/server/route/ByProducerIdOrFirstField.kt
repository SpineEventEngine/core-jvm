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

package io.spine.server.route

import io.spine.base.EventMessage
import io.spine.core.EventContext

/**
 * An event routing strategy that first attempts to route by producer ID and falls back
 * to routing by the first field if no producer ID is found.
 *
 * This routing combines two strategies:
 *  1. [ByProducerId] — attempts to route using the producer ID from event context.
 *  2. [ByFirstEventField] — falls back to using the first field of the event message.
 *
 * @param I The type of entity identifiers this route produces.
 * @param idClass The class object representing the type of entity identifiers.
 */
internal class ByProducerIdOrFirstField<I : Any>(idClass: Class<I>) : EventRoute<I, EventMessage> {

    private val byProducerId = ByProducerId<I>()
    private val byFirstField = ByFirstEventField(idClass, EventMessage::class.java)

    /**
     * Routes the event message by first attempting to use the producer ID,
     * falling back to the first matching field if no producer ID is found.
     *
     * @param message The event message to route.
     * @param context The context of the event message.
     * @return A set of entity identifiers determined by the routing strategy.
     */
    override fun invoke(message: EventMessage, context: EventContext): Set<I> {
        var ids = byProducerId(message, context)
        if (ids.isEmpty()) {
            ids = byFirstField(message, context)
        }
        return ids
    }
}
