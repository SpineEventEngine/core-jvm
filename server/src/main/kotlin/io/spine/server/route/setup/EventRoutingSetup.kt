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

import io.spine.base.EventMessage
import io.spine.core.EventContext
import io.spine.server.entity.Entity
import io.spine.server.route.EventRouting
import io.spine.server.route.EventRoutingMap

/**
 * The base interface for generated classes that customize [EventRouting] for
 * a class of entities that handle events.
 *
 * @param I The type of the entity identifiers.
 */
public interface EventRoutingSetup<I : Any> :
    RoutingSetup<I, EventMessage, EventContext, Set<I>, EventRouting<I>> {

    public companion object {

        /**
         * Configures the [EventRouting] for a repository, if
         * a corresponding routing setup class exists.
         *
         * The setup class, if available, is determined based
         * on the entity class managed by the repository.
         * Once found, its [setup] function is invoked to customize the routing.
         *
         * If no setup class is found, this function has no effect.
         *
         * @param cls The class of entities managed by the repository.
         * @param routing The [EventRouting] instance to be customized.
         */
        @JvmStatic
        public fun <I : Any> apply(
            cls: Class<out Entity<I, *>>,
            routing: EventRouting<I>
        ) {
            val found = RoutingSetupRegistry.find(cls, EventRoutingSetup::class.java)
            found?.let {
                @Suppress("UNCHECKED_CAST")
                (it as EventRoutingSetup<I>).setup(routing)
            } ?: run {
                // Use reflection-based schema, if any.
                val classRouting = EventRoutingMap(cls)
                classRouting.addTo(routing)
            }
        }
    }
}
