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

import io.spine.core.Version

/**
 * Lazily loads up to a requested number of the most recent items of
 * an entity's durable history, newest first.
 *
 * A repository installs a loader on each entity it creates or loads, so
 * that the [recent history reads][RecentHistory.read] are served from
 * the durable storage of the entity without eagerly reading it on every
 * load.
 *
 * @param R The type of the loaded items.
 * @see EventHistoryLoader
 * @see StateHistoryLoader
 */
internal interface HistoryLoader<R : Any> {

    /**
     * Loads up to [depth] most recent items of the entity's history,
     * newest first.
     *
     * When [startingFrom] is given, only the items with versions strictly
     * lower than it are loaded — so a read may continue below the items
     * it has already obtained. `null` starts from the newest item.
     *
     * @param depth The maximum number of the most recent items to load; positive.
     * @param startingFrom If set, only the items with versions lower than this one are loaded.
     * @return An iterator over the loaded items, newest first.
     */
    fun load(depth: Int, startingFrom: Version?): Iterator<R>
}
