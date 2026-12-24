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

import com.google.protobuf.Timestamp
import io.spine.core.Version

/**
 * Loads the recorded state history of an entity from the durable storage.
 *
 * An instance is installed on the [AbstractEntity] by the repository
 * owning the entity — see
 * `AbstractEntityRepository.recordStateHistory()`. An entity created outside
 * a repository has no loader, and its state history reads come back empty.
 *
 * @see io.spine.server.entity.storage.EntityStateHistoryStorage
 */
internal interface StateHistoryLoader : HistoryLoader<EntityRecord> {

    /**
     * Loads up to [depth] most recent state records of the entity,
     * ordered from newer to older.
     *
     * When [startingFrom] is given, only the records with versions strictly
     * lower than it are loaded. `null` starts from the newest record.
     *
     * @param depth The maximum number of the records to load.
     * @param startingFrom If set, only the records with versions lower than this one are loaded.
     */
    override fun load(depth: Int, startingFrom: Version?): Iterator<EntityRecord>

    /**
     * Loads the state record the entity had at the given time, or `null`
     * if the recorded history does not retain it.
     *
     * @param at The point in time to look at.
     */
    fun stateAt(at: Timestamp): EntityRecord?
}
