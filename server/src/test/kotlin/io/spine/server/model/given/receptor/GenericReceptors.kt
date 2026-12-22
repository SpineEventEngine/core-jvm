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

/**
 * A subscriber whose receptor declares a type parameter bound by an event class.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class GenericSubscriber : AbstractSubscriber() {

    @Subscribe
    @Suppress(
        "UNUSED_PARAMETER",
        "FINAL_UPPER_BOUND" /* Tests need a type parameter. */
    )
    fun <E : PmProjectCreated> on(event: E) = Unit
}

/**
 * A reactor whose receptor declares two type parameters.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class TwoTypeParametersReactor : AbstractEventReactor() {

    @React
    @Suppress(
        "UNUSED_PARAMETER",
        "FINAL_UPPER_BOUND" /* Tests need a type parameter. */
    )
    fun <E : PmProjectCreated, C : EventContext> on(event: E, context: C): NoReaction =
        NoReaction.getDefaultInstance()
}

/**
 * A subscriber whose generic receptor also has a parameter of a wrong type.
 */
@Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
internal class GenericSubscriberWithWrongParameter : AbstractSubscriber() {

    @Subscribe
    @Suppress(
        "UNUSED_PARAMETER",
        "FINAL_UPPER_BOUND" /* Tests need a type parameter. */
    )
    fun <E : PmProjectCreated> on(event: E, note: String) = Unit
}

/**
 * A generic subscriber whose receptor declares no type parameters of its own.
 */
internal class GenericClassSubscriber<T> : AbstractSubscriber() {

    @Subscribe
    fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated) = Unit
}
