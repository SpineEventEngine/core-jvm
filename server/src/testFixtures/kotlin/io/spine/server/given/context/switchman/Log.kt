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

package io.spine.server.given.context.switchman

import com.google.common.collect.ImmutableSet
import io.spine.base.Time
import io.spine.server.aggregate.Aggregate
import io.spine.server.aggregate.AggregateRepository
import io.spine.server.event.React
import io.spine.server.given.context.switchman.event.SwitchPositionConfirmed
import io.spine.server.given.context.switchman.event.SwitchWorkRecorded
import io.spine.server.given.context.switchman.event.SwitchmanAbsenceRecorded
import io.spine.server.given.context.switchman.event.switchWorkRecorded
import io.spine.server.given.context.switchman.event.switchmanAbsenceRecorded
import io.spine.server.given.context.switchman.rejection.Rejections.SwitchmanUnavailable
import io.spine.server.route.EventRouting

/**
 * The aggregate that accumulates information about switchman work and absence.
 *
 * There's only one log per system.
 */
class Log : Aggregate<Long, LogState, LogState.Builder>() {

    @React
    internal fun on(rejection: SwitchmanUnavailable): SwitchmanAbsenceRecorded {
        val event = switchmanAbsenceRecorded {
            switchmanName = rejection.switchmanName
            timestamp = Time.currentTime()
        }
        alter {
            addMissingSwitchman(event.switchmanName)
        }
        return event
    }

    @React
    internal fun on(event: SwitchPositionConfirmed): SwitchWorkRecorded {
        val recorded = switchWorkRecorded {
            switchId = event.switchId
            switchmanName = event.switchmanName
        }
        alter {
            val switchmanName = recorded.switchmanName
            val currentCount = countersMap[switchmanName]
            putCounters(
                switchmanName,
                if (currentCount == null) 1 else currentCount + 1
            )
        }
        return recorded
    }

    /**
     * The repository with default routing functions that route to the singleton aggregate.
     */
    class Repository : AggregateRepository<Long, Log, LogState>() {

        override fun setupEventRouting(routing: EventRouting<Long>) {
            super.setupEventRouting(routing)
            routing.replaceDefault { _, _ -> SINGLETON_ID_SET }
        }

        companion object {
            private val SINGLETON_ID_SET = ImmutableSet.of(ID)
        }
    }

    companion object {

        /** The ID of the singleton log.  */
        const val ID = 42L
    }
}
