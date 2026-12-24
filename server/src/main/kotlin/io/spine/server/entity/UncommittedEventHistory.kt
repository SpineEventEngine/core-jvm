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
 * The events produced by an entity during the current dispatch that are not yet stored.
 *
 * Since the event-sourcing cutover, an entity no longer replays events to rebuild its
 * state, so this class no longer segments the events by snapshots — it is a plain, ordered
 * list of the events emitted by the current command or reaction. The framework records the
 * produced events here on the [SignalDispatchingEntity] after a successful dispatch, stores
 * them into the append-only journal alongside the latest state record, and then [commits][commit].
 */
internal class UncommittedEventHistory {

    private val events = mutableListOf<Event>()

    /**
     * Records the events produced during the current dispatch.
     *
     * Rejection events are not journaled and are ignored.
     *
     * @param produced The events emitted by the current command handler or reactor.
     * @return The events kept for journaling by this call, in the order of emission.
     */
    fun record(produced: Iterable<Event>): List<Event> {
        val kept = ImmutableList.builder<Event>()
        for (event in produced) {
            if (!event.isRejection) {
                events.add(event)
                kept.add(event)
            }
        }
        return kept.build()
    }

    /**
     * Obtains the uncommitted events as an immutable list.
     *
     * The returned list is empty when there are no uncommitted events.
     */
    fun list(): List<Event> = ImmutableList.copyOf(events)

    /**
     * Returns all uncommitted events.
     */
    fun events(): UncommittedEvents =
        UncommittedEvents.ofNone()
            .append(events)

    /**
     * Tells if this history contains any uncommitted events.
     */
    fun hasEvents(): Boolean = events.isNotEmpty()

    /**
     * Marks the recorded events as stored and no longer uncommitted.
     */
    fun commit() {
        events.clear()
    }
}
