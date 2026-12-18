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

import io.spine.server.aggregate.Aggregate
import io.spine.server.command.Assign
import io.spine.server.given.context.switchman.command.SetSwitch
import io.spine.server.given.context.switchman.event.SwitchPositionConfirmed
import io.spine.server.given.context.switchman.event.switchPositionConfirmed

/**
 * The aggregate that handles commands send to a switchman.
 */
class Switchman internal constructor(id: String) :
    Aggregate<String, SwitchmanLog, SwitchmanLog.Builder>(id) {

    @Assign
    internal fun on(cmd: SetSwitch): SwitchPositionConfirmed {
        val event = switchPositionConfirmed {
            switchmanName = id()
            switchId = cmd.switchId
            position = cmd.position
        }
        alter {
            name = event.switchmanName
            switchCount += 1
        }
        return event
    }
}
