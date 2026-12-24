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

package io.spine.testing.server.blackbox

import io.spine.base.EntityState
import io.spine.server.BoundedContextBuilder
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.testing.server.entity.EntitySubject
import kotlin.reflect.KClass

/**
 * Creates [EntitySubject] for the entity of the type [E] with the given ID of type [I].
 */
public inline fun <reified E : Entity<I, out EntityState<I>>, I : Any> BlackBox.assertEntity(
    id: I
): EntitySubject =
    assertEntity(id, E::class.java)

/**
 * Creates a [BlackBox] with the given repositories.
 */
public fun blackBoxWith(vararg repository: Repository<*, *>): BlackBox {
    val context = BoundedContextBuilder.assumingTests()
    repository.forEach {
        context.add(it)
    }
    return BlackBox.from(context)
}

/**
 * Creates a [BlackBox] with the given classes of entities.
 */
public fun <I : Any, S : EntityState<I>, E : Entity<I, out S>> blackBoxWith(
    vararg entityClass: KClass<out E>
): BlackBox {
    val context = BoundedContextBuilder.assumingTests()
    entityClass.forEach {
        context.add(it.java)
    }
    return BlackBox.from(context)
}
