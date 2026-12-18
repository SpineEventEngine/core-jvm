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

import io.spine.server.aggregate.AggregateRepository
import io.spine.server.given.context.switchman.command.SetSwitch
import io.spine.server.given.context.switchman.rejection.SwitchmanUnavailable
import io.spine.server.route.CommandRouting
import io.spine.server.route.CommandRouting.Companion.unableToRoute

/**
 * A repository that fires a rejection in response to a command with a particular
 * value of the target aggregate ID.
 */
class SwitchmanBureau : AggregateRepository<String, Switchman, SwitchmanLog>() {

    override fun setupCommandRouting(routing: CommandRouting<String>) {
        super.setupCommandRouting(routing)
        routing.route<SetSwitch> { cmd, _ -> routeToSwitchman(cmd) }
    }

    companion object {

        /**
         * The ID of the aggregate for which a [command][SetSwitch] would be rejected.
         */
        const val MISSING_SWITCHMAN_NAME = "Petrovich"

        /**
         * Returns the route to a switchman, checking whether he is available.
         *
         * In case the switchman isn't available, throws a `RuntimeException`.
         */
        private fun routeToSwitchman(cmd: SetSwitch): String {
            val name = cmd.switchmanName
            if (name == MISSING_SWITCHMAN_NAME) {
                unableToRoute(
                    cmd,
                    SwitchmanUnavailable.newBuilder()
                        .setSwitchmanName(name)
                        .build()
                )
            }
            return name
        }
    }
}
