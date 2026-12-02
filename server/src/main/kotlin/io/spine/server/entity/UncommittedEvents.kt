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

package io.spine.server.entity

import com.google.common.collect.ImmutableList
import io.spine.core.Event

/**
 * The list of uncommitted events of a [SignalDispatchingEntity].
 */
internal class UncommittedEvents
private constructor(private val events: ImmutableList<Event>) {

    /**
     * Obtains the list of events.
     *
     * @return The list of uncommitted events.
     */
    fun list(): ImmutableList<Event> = events

    /**
     * Creates a new instance of `UncommittedEvents` with this [list] appended
     * with the given `events`.
     *
     * If this `UncommittedEvents` list or the given `Iterable` is not empty,
     * then the resulting instance is not empty as well.
     *
     * @param newEvents The events to append.
     * @return New `UncommittedEvents` instance.
     */
    fun append(newEvents: Iterable<Event>): UncommittedEvents {
        val newList = ImmutableList.builder<Event>()
            .addAll(events)
            .addAll(newEvents)
            .build()
        return UncommittedEvents(newList)
    }

    companion object {

        private val EMPTY = UncommittedEvents(ImmutableList.of())

        /**
         * Returns an empty list of events.
         */
        fun ofNone(): UncommittedEvents = EMPTY
    }
}
