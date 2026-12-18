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
import io.spine.base.EntityState
import io.spine.core.Version
import io.spine.protobuf.AnyPacker

/**
 * The recent history of states of an [AbstractEntity].
 *
 * The states are read from the durable state history via the loader
 * installed on the [AbstractEntity] by the repository
 * of the entity, and cached for the lifetime of the entity instance —
 * see [RecentHistory]. Records are unpacked into the entity state type
 * eagerly when appended and lazily when traversed from storage; a cached
 * record is served without unpacking it again.
 *
 * The repository installs the loader unconditionally; whether it records
 * the state history gates only the loader behavior — while the recording
 * is off, reading through the loader fails fast. An entity created outside
 * a repository has no loader at all, so the reads serve only
 * the [appended][append] states, if any, and [stateAt] answers `null`.
 *
 * @param S The type of the entity state.
 */
internal class RecentStateHistory<S : EntityState<*>> :
    RecentHistory<EntityRecord, S, StateHistoryLoader>() {

    /**
     * Returns the state the entity had at the given time if the recorded
     * history retains it.
     *
     * `null` means the question cannot be answered from the retained
     * window — the time either precedes the oldest retained record or
     * predates the entity itself — or that the entity was created outside
     * a repository and has no recorded history at all.
     *
     * @param at The point in time to look at.
     */
    fun stateAt(at: Timestamp): S? =
        loader()?.stateAt(at)
            ?.unpackState()

    override fun toItem(record: EntityRecord): S = record.unpackState()

    override fun versionOf(record: EntityRecord): Version = record.version
}

/**
 * Extracts the entity state of the given type from this record.
 */
private fun <S : EntityState<*>> EntityRecord.unpackState(): S {
    // The cast is safe: the record holds the state of the entity
    // whose history is being read.
    @Suppress("UNCHECKED_CAST")
    return AnyPacker.unpack(state) as S
}
