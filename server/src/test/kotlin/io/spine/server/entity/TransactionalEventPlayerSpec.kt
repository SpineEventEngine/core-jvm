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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.core.Event
import io.spine.core.Versions.increment
import io.spine.core.Versions.zero
import io.spine.server.dispatch.BatchDispatchOutcome
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.Success
import io.spine.server.test.shared.StringEntity
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent.arbitrary
import io.spine.server.type.given.GivenEvent.withVersion
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`TransactionalEventPlayer` should")
internal class TransactionalEventPlayerSpec {

    @Test
    fun `require active transaction to play events`() {
        shouldThrow<IllegalStateException> {
            TxPlayingEntity().play(arbitrary())
        }
    }

    @Test
    fun `delegate applying events to transaction when playing`() {
        val entity = TxPlayingEntity()
        // Constructing the transaction injects it into the entity.
        val tx = RecordingTransaction(entity, active = true, stateChanged = false)
        val v1 = increment(zero())
        val firstEvent = withVersion(v1)
        val secondEvent = withVersion(increment(v1))

        entity.play(listOf(firstEvent, secondEvent))

        tx.dispatched(firstEvent) shouldBe true
        tx.dispatched(secondEvent) shouldBe true
    }

    /**
     * Stub implementation of [TransactionalEntity].
     */
    private class TxPlayingEntity :
        TransactionalEntity<String, StringEntity, StringEntity.Builder>("`TxPlayingEntity` ID"),
        EventPlayer {

        override fun play(events: Iterable<Event>): BatchDispatchOutcome =
            EventPlayer.forTransactionOf(this).play(events)
    }

    /**
     * Stub implementation of [Transaction] that records the events dispatched to it.
     */
    private class RecordingTransaction(
        entity: TxPlayingEntity,
        active: Boolean,
        stateChanged: Boolean
    ) : EventPlayingTransaction<String, TxPlayingEntity, StringEntity, StringEntity.Builder>(
        entity
    ) {

        private val dispatchedEvents = mutableListOf<Event>()

        init {
            if (!active) {
                deactivate()
            }
            if (stateChanged) {
                markStateChanged()
            }
        }

        override fun dispatch(entity: TxPlayingEntity, event: EventEnvelope): DispatchOutcome {
            val outer = event.outerObject()
            dispatchedEvents.add(outer)
            return DispatchOutcome.newBuilder()
                .setPropagatedSignal(outer.messageId())
                .setSuccess(Success.getDefaultInstance())
                .build()
        }

        override fun createVersionIncrement(event: EventEnvelope): VersionIncrement =
            VersionIncrement.fromEvent(event)

        fun dispatched(event: Event): Boolean = dispatchedEvents.contains(event)
    }
}
