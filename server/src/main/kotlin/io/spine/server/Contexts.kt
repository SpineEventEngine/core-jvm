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

@file:JvmName("Contexts")

package io.spine.server

import io.spine.base.EntityState
import io.spine.server.entity.Entity
import kotlin.reflect.KClass

/**
 * Adds the specified entity class to this `BoundedContextBuilder`.
 *
 * A default repository instance will be created for this class.
 * This instance will be added to the repository registration list for
 * the bounded context being built.
 *
 * @param I The type of entity identifiers.
 * @param E The type of entities.
 */
public inline fun <reified I : Any, reified S : EntityState<I>, reified E : Entity<I, out S>>
        BoundedContextBuilder.add(entity: KClass<out E>) {
    add(entity.java)
}
