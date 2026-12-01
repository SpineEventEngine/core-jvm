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

package io.spine.server.delivery.given

import io.spine.core.Subscribe
import io.spine.core.Where
import io.spine.server.projection.Projection
import io.spine.server.type.EventEnvelope
import io.spine.test.delivery.FilteredTally
import io.spine.test.delivery.NumberAdded
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Applies to a [FilteredTally] only the [NumberAdded] events of
 * the [accepted calculator][ACCEPTED_CALCULATOR].
 */
internal class FilteredTallyView : Projection<String, FilteredTally, FilteredTally.Builder>() {

    @Subscribe
    fun on(@Where(field = "calculator_id", equals = ACCEPTED_CALCULATOR) event: NumberAdded) =
        alter { addValue(event.value * TallyWeight.value) }

    companion object {

        /**
         * The ID of the calculator whose events the filter of the subscriber method accepts.
         */
        const val ACCEPTED_CALCULATOR = "accepted"
    }
}

/**
 * A repository of [FilteredTallyView]s, which routes each [NumberAdded] event to the tally
 * of its calculator and remembers the calculators of the events it routes.
 *
 * Live delivery routes only the events that the filter accepts, so the calculators
 * tell whether a catch-up routes the other events too.
 */
internal class FilteredTallyRepository : TallyRepository<FilteredTallyView, FilteredTally>() {

    private val routed = CopyOnWriteArrayList<String>()

    /**
     * The calculator IDs of the [NumberAdded] events this repository routed,
     * in the order routed.
     */
    val routedCalculators: List<String>
        get() = routed.toList()

    override fun route(event: EventEnvelope): Set<String> {
        val message = event.message()
        if (message is NumberAdded) {
            routed.add(message.calculatorId)
        }
        return super.route(event)
    }

    override fun valuesIn(state: FilteredTally): List<Int> = state.valueList
}
