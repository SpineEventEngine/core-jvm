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

import com.google.errorprone.annotations.Immutable
import io.spine.annotation.Internal
import io.spine.base.EntityState
import io.spine.code.proto.EntityStateOption
import io.spine.option.EntityOption.Visibility
import io.spine.option.EntityOption.Visibility.INTERNAL
import io.spine.option.EntityOption.Visibility.PUBLIC
import io.spine.type.TypeName
import java.io.Serial
import java.io.Serializable
import java.util.*

/**
 * The visibility of an entity type.
 *
 * The visibility of an entity is defined by the `(entity).visibility` option of its state.
 * See [Visibility] for the meaning of the [PUBLIC] and [INTERNAL] levels. A deprecated level
 * counts as the level it is treated as: `NONE` as [INTERNAL], and `SUBSCRIBE`, `QUERY`, and
 * `FULL` as [PUBLIC].
 *
 * The server applies the visibility as follows:
 *
 *  1. The `Stand` of a Bounded Context serves only [PUBLIC] states to subscriptions and queries
 *     that come through the client API, whichever context they come from.
 *  2. The entities of the Bounded Context query its states of any visibility
 *     with [select][io.spine.server.query.Querying.select].
 *  3. The integration broker of the Bounded Context publishes the updates of
 *     its [PUBLIC] states only.
 *  4. Building a Bounded Context fails with
 *     [InsufficientVisibilityError][io.spine.server.event.model.InsufficientVisibilityError]
 *     if one of its receptors subscribes to an [INTERNAL] state that the context does not serve.
 */
@Immutable
@Internal
public class EntityVisibility private constructor(
    private val value: Visibility
) : Serializable {

    /**
     * Tells if the entity state is [PUBLIC].
     */
    public fun isPublic(): Boolean = value == PUBLIC

    /**
     * Tells if the entity state is [INTERNAL].
     */
    public fun isInternal(): Boolean = value == INTERNAL

    /**
     * Tells if this visibility matches the given level.
     *
     * A deprecated level matches the level it is treated as.
     *
     * @param visibility The visibility to compare to.
     * @return `true` if this visibility is of the given level, `false` otherwise.
     */
    public fun matches(visibility: Visibility): Boolean = value == level(visibility)

    override fun toString(): String = value.name

    public companion object {

        @Serial
        private const val serialVersionUID = 0L

        /**
         * Obtains an instance of `EntityVisibility` for the given entity state class.
         *
         * Returns `Optional.empty()`, if the given message is not an `Entity`,
         * i.e., has no corresponding option defined.
         *
         * @param stateClass The entity state class.
         * @return new instance.
         */
        @JvmStatic
        public fun of(stateClass: Class<out EntityState<*>>): Optional<EntityVisibility> {
            val descriptor = TypeName.of(stateClass).messageDescriptor()
            val option = EntityStateOption.valueOf(descriptor)
            if (option.isEmpty) {
                return Optional.empty<EntityVisibility>()
            }
            val visibility = level(option.get().visibility)
            return Optional.of(EntityVisibility(visibility))
        }

        /**
         * Obtains the level that the given visibility counts as: [PUBLIC] or [INTERNAL].
         *
         * A level unknown to this version of the framework counts as [INTERNAL],
         * so that it does not expose the entity state.
         */
        @Suppress("DEPRECATION") // Maps the deprecated levels.
        private fun level(visibility: Visibility): Visibility = when (visibility) {
            PUBLIC,
            Visibility.SUBSCRIBE,
            Visibility.QUERY,
            Visibility.FULL -> PUBLIC

            INTERNAL,
            Visibility.NONE,
            Visibility.UNRECOGNIZED -> INTERNAL
        }
    }
}
