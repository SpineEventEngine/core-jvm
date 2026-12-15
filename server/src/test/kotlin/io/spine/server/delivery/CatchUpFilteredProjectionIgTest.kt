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

package io.spine.server.delivery

import com.google.protobuf.Timestamp
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps.subtract
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.spine.base.Time.currentTime
import io.spine.server.delivery.CatchUpStatus.COMPLETED
import io.spine.server.delivery.InboxMessageStatus.TO_CATCH_UP
import io.spine.server.delivery.given.FilteredTallyRepository
import io.spine.server.delivery.given.FilteredTallyView
import io.spine.server.delivery.given.RecordingInboxStorage
import io.spine.server.delivery.given.TallyWeight
import io.spine.server.singleTenantContext
import io.spine.system.server.DiagnosticMonitor
import io.spine.test.delivery.FilteredTally
import io.spine.test.delivery.NumberAdded
import io.spine.test.delivery.numberAdded
import io.spine.testing.SlowTest
import io.spine.testing.server.blackbox.BlackBox
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests a catch-up of a projection whose subscriber method has a field filter.
 *
 * Live delivery sends a projection only the events that the filter accepts.
 * A catch-up must send the same events.
 */
@SlowTest
@DisplayName("Catch-up of a projection with a field filter should")
internal class CatchUpFilteredProjectionIgTest : AbstractCatchUpIgTest() {

    private val inboxStorage = RecordingInboxStorage()
    private val tallies = FilteredTallyRepository()
    private val monitor = DiagnosticMonitor()

    @BeforeEach
    @AfterEach
    fun restoreTallyWeight() {
        TallyWeight.reset()
    }

    @Test
    fun `apply the accepted events and leave the state that live delivery leaves`() {
        useDelivery(UniformAcrossAllShards.forNumber(SHARDS)) { builder ->
            builder.setCatchUpPageSize(PAGE_SIZE)
        }
        blackBox(context()).use { box ->
            val since = emitCalculatorHistory(box)
            withClue("The tallies built by live delivery") {
                tallyValues() shouldBe expectedValues(weight = 1)
            }

            TallyWeight.value = CAUGHT_UP_WEIGHT
            tallies.catchUpAll(since)

            assertSoftly {
                failures.shouldBeEmpty()
                withClue("The handler failures") {
                    monitor.handlerFailureEvents().shouldBeEmpty()
                }
                withClue("The routing failures") {
                    monitor.routingFailures().shouldBeEmpty()
                }
                jobStatuses(TALLY_TYPE) shouldBe listOf(COMPLETED)
                withClue("The tallies rebuilt by the catch-up") {
                    tallyValues() shouldBe expectedValues(weight = CAUGHT_UP_WEIGHT)
                }
                undelivered().shouldBeEmpty()
            }
        }
    }

    @Test
    fun `send no rejected event to an inbox, nor route it`() {
        useDelivery(UniformAcrossAllShards.forNumber(SHARDS)) { builder ->
            builder.setInboxStorage(inboxStorage)
        }
        blackBox(context()).use { box ->
            val since = emitCalculatorHistory(box)
            tallies.catchUpAll(since)

            val caughtUp = inboxStorage.messagesSent()
                .filter { it.status == TO_CATCH_UP && it.hasEvent() }
                .map { it.event.enclosedMessage() }
                .filterIsInstance<NumberAdded>()
            assertSoftly {
                failures.shouldBeEmpty()
                jobStatuses(TALLY_TYPE) shouldBe listOf(COMPLETED)
                withClue("The events sent to the inboxes for the catch-up") {
                    caughtUp.shouldNotBeEmpty()
                    caughtUp.map { it.calculatorId }.distinct() shouldBe listOf(ACCEPTED)
                }
                withClue("The calculators of the routed events") {
                    tallies.routedCalculators.distinct() shouldBe listOf(ACCEPTED)
                }
            }
        }
    }

    @Test
    fun `send its start signal to each requested instance`() {
        useDelivery(UniformAcrossAllShards.forNumber(SHARDS)) { builder ->
            builder.setInboxStorage(inboxStorage)
        }
        blackBox(context()).use { box ->
            val since = emitCalculatorHistory(box)

            TallyWeight.value = CAUGHT_UP_WEIGHT
            val job = tallies.catchUp(since, CALCULATORS.toSet())

            assertSoftly {
                failures.shouldBeEmpty()
                jobStatuses(TALLY_TYPE) shouldBe listOf(COMPLETED)
                withClue("The instances prepared for the catch-up") {
                    inboxStorage.reportsOf(job) shouldContainExactlyInAnyOrder CALCULATORS
                }
                withClue("The tallies rebuilt by the catch-up") {
                    tallyValues() shouldBe expectedValues(weight = CAUGHT_UP_WEIGHT)
                }
                undelivered().shouldBeEmpty()
            }
        }
    }

    /**
     * Creates a context with the [tallies] and the [monitor].
     */
    private fun context() = singleTenantContext("FilteredTallies") {
        add(tallies)
        addEventDispatcher(monitor)
    }

    /**
     * Posts each of the [HISTORY] values to the [ACCEPTED] calculator and then
     * to the [REJECTED] one.
     *
     * Then waits until the events are older than the turbulence period of a catch-up.
     *
     * @return The time since when to catch up, which precedes the events.
     */
    private fun emitCalculatorHistory(box: BlackBox): Timestamp {
        val since = subtract(currentTime(), Durations.fromMinutes(1))
        HISTORY.forEach { number ->
            CALCULATORS.forEach { calculator ->
                box.receivesEvent(numberAdded {
                    calculatorId = calculator
                    value = number
                })
            }
        }
        waitPastTurbulence()
        return since
    }

    /**
     * Returns the values of the tally of each calculator,
     * or `null` for a tally that is not stored.
     */
    private fun tallyValues(): Map<String, List<Int>?> =
        CALCULATORS.associateWith { tallies.valuesOf(it) }

    /**
     * Returns the values of the tally of each calculator after the tallies apply
     * the history at the given weight.
     *
     * Only the events of the [ACCEPTED] calculator are applied, so the tally of
     * the [REJECTED] one is not stored.
     */
    private fun expectedValues(weight: Int): Map<String, List<Int>?> = mapOf(
        ACCEPTED to HISTORY.map { it * weight },
        REJECTED to null
    )

    private companion object {

        const val ACCEPTED = FilteredTallyView.ACCEPTED_CALCULATOR
        const val REJECTED = "rejected"

        /**
         * The calculators to which the history is posted, in the order posted.
         */
        val CALCULATORS = listOf(ACCEPTED, REJECTED)

        /**
         * The values posted to each calculator, in the order posted.
         */
        val HISTORY = listOf(1, 2, 3)

        const val SHARDS = 3

        /**
         * The size of a page of a catch-up.
         *
         * A page is stripped of the events with the time of its last event. So a page
         * of two events dispatches only the first of them, and each event of
         * the [REJECTED] calculator is dispatched in a round of its own.
         */
        const val PAGE_SIZE = 2

        const val CAUGHT_UP_WEIGHT = 100

        val TALLY_TYPE: TypeName = TypeName.of(FilteredTally::class.java)
    }
}
