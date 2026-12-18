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

package io.spine.server.procman

import io.kotest.matchers.collections.shouldContain
import io.spine.core.Event
import io.spine.core.Version
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.Transaction
import io.spine.server.entity.TransactionListener
import io.spine.server.entity.TransactionTest
import io.spine.server.entity.given.tx.Id
import io.spine.server.entity.given.tx.PmState
import io.spine.server.entity.given.tx.TxProcessManager
import io.spine.server.type.EventEnvelope
import org.junit.jupiter.api.DisplayName

private typealias PmEntity = ProcessManager<Id, PmState, PmState.Builder>
private typealias PmTx = Transaction<Id, PmEntity, PmState, PmState.Builder>

@DisplayName("`PmTransaction` should")
internal class PmTransactionSpec :
    TransactionTest<Id, PmEntity, PmState, PmState.Builder>() {

    override fun createTx(entity: PmEntity): PmTx =
        PmTransaction(entity)

    override fun createTx(entity: PmEntity, state: PmState, version: Version): PmTx =
        PmTransaction(entity, state, version)

    override fun createTx(entity: PmEntity, listener: TransactionListener<Id>): PmTx {
        val transaction = PmTransaction(entity)
        transaction.setListener(listener)
        return transaction
    }

    override fun createEntity(): PmEntity = TxProcessManager(id())

    override fun newState(): PmState =
        PmState.newBuilder()
            .setId(id())
            .setName("The new project name for procman tx tests")
            .build()

    override fun checkEventReceived(entity: PmEntity, event: Event) {
        val processManager = entity as TxProcessManager
        val actualMessage = unpack(event.message)
        processManager.receivedEvents() shouldContain actualMessage
    }

    override fun applyEvent(tx: PmTx, event: Event): DispatchOutcome {
        val cast = tx as PmTransaction<*, *, *>
        val envelope = EventEnvelope.of(event)
        return cast.dispatchEvent(envelope)
    }
}
