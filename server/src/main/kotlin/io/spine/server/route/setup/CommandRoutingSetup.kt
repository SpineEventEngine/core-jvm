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

package io.spine.server.route.setup

import io.spine.base.CommandMessage
import io.spine.core.CommandContext
import io.spine.server.entity.Entity
import io.spine.server.route.CommandRouting
import io.spine.server.route.CommandRoutingMap

/**
 * The base interface for generated classes that customize [CommandRouting] for
 * a class of entities that handle commands.
 *
 * @param I The type of the entity identifiers.
 */
public interface CommandRoutingSetup<I : Any> :
    RoutingSetup<I, CommandMessage, CommandContext, I, CommandRouting<I>> {

    public companion object {

        /**
         * Configures the [CommandRouting] for a repository,
         * if a corresponding routing setup class exists.
         *
         * The setup class, if available, is determined based
         * on the entity class managed by the repository.
         * Once found, its [setup] function is invoked to customize the routing.
         *
         * If no setup class is found, this function has no effect.
         *
         * @param cls The class of entities managed by the repository.
         * @param routing The [CommandRouting] instance to be customized.
         * @return `true` if the generated setup class was found and applied, `false` otherwise.
         */
        @JvmStatic
        public fun <I : Any> apply(
            cls: Class<out Entity<I, *>>,
            routing: CommandRouting<I>
        ) {
            val found = RoutingSetupRegistry.find(cls, CommandRoutingSetup::class.java)
            found?.let {
                @Suppress("UNCHECKED_CAST")
                (it as CommandRoutingSetup<I>).setup(routing)
            } ?: run {
                // Use reflection-based schema, if any.
                val classRouting = CommandRoutingMap<I>(cls)
                classRouting.addTo(routing)
            }
        }
    }
}
