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
import io.spine.test.procman.event.PmProjectCreated

/**
 * A subscriber whose receptor has a default value of the context parameter.
 */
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
internal class OverloadedSubscriber : AbstractSubscriber() {

    @Subscribe
    @JvmOverloads
    @Suppress("UNUSED_PARAMETER")
    fun on(
        event: PmProjectCreated,
        context: EventContext = EventContext.getDefaultInstance()
    ) = Unit
}
