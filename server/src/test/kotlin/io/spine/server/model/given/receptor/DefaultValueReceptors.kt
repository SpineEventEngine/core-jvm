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

package io.spine.server.model.given.receptor

import io.spine.core.EventContext
import io.spine.core.Subscribe
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.ReceptorRules
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmTaskAdded

/**
 * A subscriber whose receptor has a default value of the context parameter.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class DefaultContextSubscriber : AbstractSubscriber() {

    @Subscribe
    @Suppress("UNUSED_PARAMETER")
    fun on(
        event: PmProjectCreated,
        context: EventContext = EventContext.getDefaultInstance()
    ) = Unit
}

/**
 * A reactor whose receptor has default values of both parameters.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class DefaultValuesReactor : AbstractEventReactor() {

    @React
    @Suppress("UNUSED_PARAMETER")
    fun on(
        event: PmProjectCreated = PmProjectCreated.getDefaultInstance(),
        context: EventContext = EventContext.getDefaultInstance()
    ): NoReaction = NoReaction.getDefaultInstance()
}

/**
 * A subscriber whose receptor is annotated with `@JvmOverloads`.
 *
 * The compiler generates the method `on(PmProjectCreated)`, annotated with
 * `@Subscribe` as the function is.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class OverloadedSubscriber : AbstractSubscriber() {

    @Subscribe
    @JvmOverloads
    @Suppress("UNUSED_PARAMETER")
    fun on(
        event: PmProjectCreated,
        context: EventContext = EventContext.getDefaultInstance()
    ) = Unit
}

/**
 * A class with a function annotated with `@JvmOverloads` among other functions
 * with the same JVM name and parameters with default values.
 *
 * The `private` function `note` has the JVM name `on` and, without its parameter with
 * the default value, the same parameters as the overload generated for the function `on`.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
internal class OverloadAmongNamesakes {

    @JvmName("on")
    private fun note(event: PmProjectCreated, note: String = "") = Unit

    @JvmOverloads
    fun on(
        event: PmProjectCreated,
        context: EventContext = EventContext.getDefaultInstance()
    ) = Unit

    fun on(event: PmTaskAdded, comment: String = "") = Unit
}

/**
 * A class with a function which declares a parameter with a default value.
 */
@Suppress("UNUSED_PARAMETER") // The function is accessed via reflection.
internal open class DefaultValueOwner {

    open fun on(
        event: PmProjectCreated,
        context: EventContext = EventContext.getDefaultInstance()
    ) = Unit
}

/**
 * A class which overrides a function with a parameter with a default value.
 *
 * The override inherits the default value, but cannot declare one of its own.
 */
internal class DefaultValueInheritor : DefaultValueOwner() {

    override fun on(event: PmProjectCreated, context: EventContext) = Unit
}
