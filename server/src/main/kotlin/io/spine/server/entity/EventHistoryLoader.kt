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

import io.spine.core.Event
import io.spine.core.Version

/**
 * Lazily loads up to a requested number of an entity's most recent journal
 * events, newest first.
 *
 * A repository installs a loader on each [SignalDispatchingEntity] it creates
 * or loads, so that the [recent event history reads][RecentEventHistory.read] are
 * served from the durable journal of the entity.
 *
 * See [SignalDispatchingRepository] for the wiring.
 */
internal fun interface EventHistoryLoader : HistoryLoader<Event> {

    /**
     * Loads up to [depth] most recent events of the entity's journal, newest first.
     *
     * When [startingFrom] is given, only the events with versions strictly
     * lower than it are loaded. `null` starts from the newest event.
     *
     * @param depth The maximum number of the most recent events to load; positive.
     * @param startingFrom If set, only the events with versions lower than this one are loaded.
     * @return An iterator over the loaded events, newest first.
     */
    override fun load(depth: Int, startingFrom: Version?): Iterator<Event>
}
