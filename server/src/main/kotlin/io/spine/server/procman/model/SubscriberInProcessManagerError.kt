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

package io.spine.server.procman.model

import io.spine.server.model.ModelError
import io.spine.server.model.reference
import io.spine.string.Diags
import io.spine.string.joinBackticked
import java.io.Serial
import java.lang.reflect.Method

/**
 * An error thrown when a class of process managers declares methods annotated with
 * [Subscribe][io.spine.core.Subscribe].
 *
 * A process manager handles events with methods annotated with
 * [React][io.spine.server.event.React]. It never calls a `@Subscribe` method, so such
 * a method would be ignored without a trace.
 *
 * @param processManagerClass The class of the process managers.
 * @param subscribers The methods annotated with `@Subscribe`, declared by the class
 *   or by its superclasses.
 */
public class SubscriberInProcessManagerError internal constructor(
    processManagerClass: Class<*>,
    subscribers: Collection<Method>
) : ModelError(messageOf(processManagerClass, subscribers)) {

    private companion object {

        @Serial
        private const val serialVersionUID: Long = 0L

        private fun messageOf(
            processManagerClass: Class<*>,
            subscribers: Collection<Method>
        ): String {
            val type = Diags.backtick(processManagerClass.name)
            val declared = if (subscribers.size == 1) "a method" else "methods"
            val methods = subscribers.map { it.reference() }
                .sorted()
                .joinBackticked()
            return "The process manager class $type declares $declared annotated with" +
                    " `@Subscribe`: $methods. A process manager never calls such methods." +
                    " Use `@React` to handle events in a process manager."
        }
    }
}
