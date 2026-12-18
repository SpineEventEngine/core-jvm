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

import io.spine.server.entity.Entity
import io.spine.type.sourceName
import java.util.ServiceLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking

/**
 * The alias to avoid generic parameters in signatures in this file.
 */
private typealias RSetup = RoutingSetup<*, *, *, *, *>

/**
 * Contains mappings from an entity class to [routing setup][RoutingSetup] instances
 * discovered for the class.
 *
 * The setup instances are created using the [ServiceLoader] that scans
 * the implementations of the following interfaces:
 *   * [CommandRoutingSetup]
 *   * [EventRoutingSetup]
 *   * [StateRoutingSetup].
 */
internal object RoutingSetupRegistry {

    private val entries: Set<Entry>

    init {
        val setupInterfaces = setOf(
            CommandRoutingSetup::class,
            EventRoutingSetup::class,
            StateRoutingSetup::class
        )
        entries = runBlocking {
            val allServices = coroutineScope {
                setupInterfaces
                    .map { setupInterface ->
                        async(Dispatchers.IO) {
                            ServiceLoader.load(setupInterface.java).toList()
                        }
                    }
                    .awaitAll()
                    .flatten()
            }

            val grouped = allServices.groupBy { it.entityClass() }
            grouped.map { (cls, setups) -> Entry(cls, setups) }.toSet()
        }
    }
    /**
     * Obtains a routing setup for the given entity class, if any.
     */
    fun find(
        entityClass: Class<out Entity<*, *>>,
        setupInterface: Class<out RSetup>
    ): RSetup? {
        val entry = entries.find { it.entityClass == entityClass }
        return entry?.find(setupInterface)
    }

    /**
     * The entry of the set of loaded setup classes.
     *
     * @property entityClass The class of entities served by the loaded setup classes.
     * @property setups The setup classes that serve routing schemas of the [entityClass].
     */
    private data class Entry(
        val entityClass: Class<out Entity<*, *>>,
        private val setups: List<RSetup>
    ) {
        init {
            require(setups.isNotEmpty()) {
                "No setups passed for the entity class `${entityClass.sourceName()}`."
            }
            // Check the consistency of grouping.
            setups.forEach { setup ->
                require(setup.entityClass() == entityClass) {
                    val setupClass = setup.javaClass.sourceName()
                    val servedBySetup = setup.entityClass().simpleName
                    "The `entityClass` (`${entityClass.simpleName}`) of the entry" +
                            " must match the property of the setup (`$setupClass`)." +
                            " Encountered: `$servedBySetup`."
                }
            }
        }

        /**
         * Finds a setup with the given superclass among those found for the [entityClass].
         */
        fun find(setupClass: Class<out RSetup>): RSetup? {
            val found = setups.find {
                setupClass.isAssignableFrom(it.javaClass)
            }
            return found
        }
    }
}
