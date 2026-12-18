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

package io.spine.server.storage

import io.spine.base.EntityState
import io.spine.core.BoundedContextName
import io.spine.server.entity.Entity
import io.spine.server.entity.model.EntityClass
import io.spine.type.TypeName

/**
 * A named group differentiating the record storages that hold records of
 * the same type.
 *
 * Several storages may store records of one type. For example, the latest
 * state of an entity and the history of its past states are both stored as
 * `EntityRecord`s, and the event stores of all Bounded Contexts store
 * `Event`s. Without a further distinction, a storage vendor mapping equal
 * record specifications to one physical storage would conflate them.
 * A `StorageGroup` provides that distinction, so each group is allocated
 * its own physical storage — a table, a kind, and the like.
 *
 * Distinct group names denote distinct physical storages. A vendor that
 * normalizes the name to satisfy its own naming rules — for example,
 * replacing the characters not allowed in SQL identifiers — must keep
 * that mapping collision-free, so that no two group names resolve to
 * one physical storage.
 *
 * The [name] is assigned by the party creating the storage: a repository
 * names the per-entity histories after the entity state, and the event
 * store of a Bounded Context is named after the context — see the [of]
 * overloads. Choosing the value is that party's decision; this type only
 * carries it.
 *
 * @property name The name of the storage group.
 */
public data class StorageGroup(public val name: String) {

    public companion object {

        /**
         * Creates a group for the entities of the given class, named after
         * the qualified Protobuf name of their state.
         *
         * @param entityClass The class of the entities served by the storage.
         */
        @JvmStatic
        public fun of(entityClass: Class<out Entity<*, *>>): StorageGroup {
            val stateClass = EntityClass.stateClassOf<EntityState<*>>(entityClass)
            val name = TypeName.of(stateClass).value()
            return StorageGroup(name)
        }

        /**
         * Creates a group for the event store of the Bounded Context with
         * the given name.
         *
         * The event stores of all Bounded Contexts of an application store
         * records of the same type, so this group is what keeps the event
         * log of each context in its own physical storage.
         *
         * The context name is taken verbatim. Mapping it to the name of
         * a physical storage — including any normalization a vendor's
         * naming rules require — is the vendor's concern, as described
         * in the class documentation.
         *
         * @param context The name of the Bounded Context served by the storage.
         */
        @JvmStatic
        public fun of(context: BoundedContextName): StorageGroup =
            StorageGroup(context.value)
    }
}
