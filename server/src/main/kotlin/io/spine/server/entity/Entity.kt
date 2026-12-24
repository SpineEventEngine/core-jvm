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

import io.spine.base.EntityState
import io.spine.core.Version
import io.spine.reflect.GenericTypeIndex
import io.spine.string.Stringifiers

/**
 * A server-side object with an [identity][io.spine.base.Identifier].
 *
 * A state of an entity is defined as a Protobuf message.
 *
 * Lifecycle flags determine if an entity is active. An entity is considered to be active if
 * the lifecycle flags are not set. If an entity is [archived][isArchived] or
 * [deleted][isDeleted], then it is regarded as inactive.
 *
 * @param I The type of the entity identifier.
 * @param S The type of the entity state.
 */
public interface Entity<I : Any, S : EntityState<I>> : WithLifecycle {

    /**
     * Obtains the identifier of the entity.
     */
    public fun id(): I

    /**
     * Obtains string representation of the entity identifier.
     *
     * The primary purpose of this method is to display the identifier in
     * human-readable form in debug and error messages.
     */
    public fun idAsString(): String = Stringifiers.toString(id())

    /**
     * Obtains the state of the entity.
     */
    public fun state(): S

    /**
     * Tells whether lifecycle flags of the entity have been changed since its initialization.
     */
    public fun lifecycleFlagsChanged(): Boolean

    /**
     * Obtains the version of the entity.
     */
    public fun version(): Version

    /**
     * Enumeration of generic type parameters of this interface.
     */
    public enum class GenericParameter(private val indexValue: Int) :
        GenericTypeIndex<Entity<*, *>> {

        /**
         * The index of the declaration of the generic parameter type `I` in
         * the [Entity] interface.
         */
        ID(0),

        /**
         * The index of the declaration of the generic parameter type `S`
         * in the [Entity] interface.
         */
        STATE(1);

        override fun index(): Int = indexValue
    }
}
