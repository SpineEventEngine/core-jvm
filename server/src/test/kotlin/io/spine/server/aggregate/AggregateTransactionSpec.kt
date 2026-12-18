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

package io.spine.server.aggregate

import io.kotest.matchers.collections.shouldContain
import io.spine.core.Event
import io.spine.core.Version
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.Transaction
import io.spine.server.entity.TransactionListener
import io.spine.server.entity.TransactionTest
import io.spine.server.entity.given.tx.AggregateState
import io.spine.server.entity.given.tx.Id
import io.spine.server.entity.given.tx.aggregateState
import io.spine.server.entity.given.tx.TxAggregate
import io.spine.server.type.EventEnvelope
import org.junit.jupiter.api.DisplayName

private typealias AggEntity = Aggregate<Id, AggregateState, AggregateState.Builder>
private typealias AggTx = Transaction<Id, AggEntity, AggregateState, AggregateState.Builder>

@DisplayName("`AggregateTransaction` should")
internal class AggregateTransactionSpec :
    TransactionTest<Id, AggEntity, AggregateState, AggregateState.Builder>() {

    override fun createTx(entity: AggEntity): AggTx =
        AggregateTransaction(entity)

    override fun createTx(entity: AggEntity, state: AggregateState, version: Version): AggTx =
        AggregateTransaction(entity, state, version)

    override fun createTx(entity: AggEntity, listener: TransactionListener<Id>): AggTx {
        val transaction = AggregateTransaction(entity)
        transaction.setListener(listener)
        return transaction
    }

    override fun createEntity(): AggEntity = TxAggregate(id())

    override fun newState(): AggregateState =
        aggregateState {
            id = id()
            name = "The new project name to set in tx"
        }

    override fun checkEventReceived(entity: AggEntity, event: Event) {
        val aggregate = entity as TxAggregate
        val actualMessage = unpack(event.message)
        aggregate.receivedEvents() shouldContain actualMessage
    }

    override fun applyEvent(tx: AggTx, event: Event): DispatchOutcome {
        val cast = tx as AggregateTransaction<*, *, *>
        val envelope = EventEnvelope.of(event)
        return cast.dispatchEvent(envelope)
    }

    // Note: the `advance version from event` case (adopting the event's own version) is not
    // applicable since the event-sourcing cutover — an `AggregateTransaction` now advances the
    // version sequentially (+1 per dispatch), exactly like a `ProcessManager`. Sequential
    // version advancement is covered by `AggregateSpec` (the `advance version` cases).
}
