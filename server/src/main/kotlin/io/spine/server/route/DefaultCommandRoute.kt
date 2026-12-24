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

package io.spine.server.route

import io.spine.base.CommandMessage
import io.spine.core.CommandContext

/**
 * Obtains an ID of a command target entity from the first field of the command message.
 *
 * @param I The type of target entity IDs.
 */
public class DefaultCommandRoute<I : Any> private constructor(cls: Class<I>) :
    CommandRoute<I, CommandMessage> {

    private val firstFieldOf = ByFirstField<I, CommandMessage, CommandContext>(cls)

    override fun invoke(message: CommandMessage, context: CommandContext): I {
        val result = firstFieldOf(message, context)
        return result
    }

    public companion object {

        /**
         * Creates a new instance.
         *
         * @param idClass The class of identifiers used for the routing.
         */
        @JvmStatic
        public fun <I : Any> newInstance(idClass: Class<I>): DefaultCommandRoute<I> =
            DefaultCommandRoute(idClass)

        /**
         * Verifies whether the passed command message potentially has a field with an entity ID.
         */
        @JvmStatic
        public fun exists(commandMessage: CommandMessage): Boolean {
            val hasAtLeastOneField = commandMessage.descriptorForType.fields.isNotEmpty()
            return hasAtLeastOneField
        }
    }
}
