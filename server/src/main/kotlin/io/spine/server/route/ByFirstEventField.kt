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
import io.spine.server.route.EventRoute.Companion.withId

/**
 * The route that obtains a producer ID from the first field of the event message.
 *
 * @param I The type of obtained IDs.
 */
internal class ByFirstEventField<I : Any, E : EventMessage>(
    idClass: Class<I>,
    val eventClass: Class<E>
) : EventRoute<I, E> {

    private val route = ByFirstField<I, E, EventContext>(idClass)

    override fun invoke(message: E, context: EventContext): Set<I> {
        val id = route(message, context)
        return withId(id)
    }
}
