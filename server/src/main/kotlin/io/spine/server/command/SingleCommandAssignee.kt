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

package io.spine.server.command

import io.spine.base.CommandMessage
import io.spine.base.EventMessage
import io.spine.core.ContractFor
import io.spine.server.BoundedContext
import io.spine.server.model.sourceName

/**
 * Abstract base for command assignees that handle only one command specified by
 * the generic parameter [C].
 *
 * A derived class overrides [handle] and annotates the override with [Assign].
 *
 * @param C the type of the commands a derived class is going to [handle].
 */
public abstract class SingleCommandAssignee<C : CommandMessage> : AbstractAssignee() {

    /**
     * The bounded context in which this assignee works.
     */
    protected lateinit var context: BoundedContext

    init {
        // This call would check that there is only one command handler
        // defined in the derived class.
        // Doing it earlier, here, in the constructor without waiting until
        // the dispatching schema is built (thus gathering the message classes),
        // allows failing faster and avoiding delayed debugging.
        checkReceivesOneCommand()
    }

    @ContractFor(handler = Assign::class)
    protected abstract fun handle(command: C): Iterable<EventMessage>

    final override fun registerWith(context: BoundedContext) {
        super.registerWith(context)
        this.context = context
    }

    private fun checkReceivesOneCommand() {
        val classes = messageClasses()
        if (classes.size > 1) {
            throw IllegalStateException(
                "`${javaClass.sourceName()}` handles too many commands:" +
                        " [${classes.joinToString()}]." +
                        " A class extending `${SingleCommandAssignee::class.java.simpleName}`" +
                        " should handle only one."
            )
        }
    }
}
