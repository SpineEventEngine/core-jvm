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

package io.spine.server.model

/**
 * The kind of a receptor that cannot filter its messages with [Where][io.spine.core.Where].
 *
 * The kind is named in diagnostics.
 *
 * @see filteredReceptor
 */
public enum class UnfilteredReceptorKind {

    /**
     * A receptor that accepts a command: a method annotated with
     * [Assign][io.spine.server.command.Assign], or with [Command][io.spine.server.command.Command]
     * that takes a command.
     *
     * A command has exactly one receptor, so there is nothing to select by a field value.
     */
    COMMAND_ACCEPTING,

    /**
     * A receptor annotated with [Subscribe][io.spine.core.Subscribe] that takes the state
     * of an entity.
     */
    STATE_SUBSCRIBER;

    /**
     * Returns the name of the kind in lower case with words separated by spaces,
     * such as `command accepting`, so that the kind reads right in a text.
     */
    override fun toString(): String = name.lowercase().replace('_', ' ')
}
