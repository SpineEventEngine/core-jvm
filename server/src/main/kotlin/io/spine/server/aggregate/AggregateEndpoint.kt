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

import com.google.common.collect.ImmutableList
import io.spine.core.Event
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.EntityLifecycleMonitor
import io.spine.server.entity.EntityMessageEndpoint
import io.spine.server.entity.TransactionListener
import io.spine.server.type.SignalEnvelope

/**
 * Abstract base for endpoints handling messages sent to aggregates.
 *
 * Since the event-sourcing cutover, an aggregate is dispatched exactly like a
 * [ProcessManager][io.spine.server.procman.ProcessManager]: the endpoint opens an
 * [AggregateTransaction] *before* invoking the receptor
 * ([runTransactionFor]), the receptor mutates [Aggregate.builder] and
 * returns its events, and the transaction validates the built state and commits. The produced
 * events are then journaled and the aggregate's latest state is persisted.
 *
 * @param I The type of aggregate IDs.
 * @param A The type of aggregates.
 * @param M The type of message envelopes.
 */
internal abstract class AggregateEndpoint<I : Any,
                                          A : Aggregate<I, *, *>,
                                          M : SignalEnvelope<*, *, *>>(
    repository: AggregateRepository<I, A, *>,
    envelope: M
) : EntityMessageEndpoint<I, A, M>(repository, envelope) {

    final override fun performDispatch(aggregateId: I): DispatchOutcome {
        val aggregate = loadOrCreate(aggregateId)
        val outcome = runTransactionFor(aggregate)
        if (outcome.hasSuccess()) {
            storeAndPost(aggregate, outcome)
        } else if (outcome.hasError()) {
            val error = outcome.error
            repository().lifecycleOf(aggregateId)
                .onDispatchingFailed(envelope(), error)
        }
        return outcome
    }

    /**
     * Opens an [AggregateTransaction] for the aggregate, dispatches the message through it,
     * and commits — mirroring `PmEndpoint.runTransactionFor`.
     *
     * The transaction is opened *before* the receptor runs, so the handler mutates
     * [builder()][Aggregate.builder] within it, and the aggregate version advances by one
     * per dispatch.
     */
    fun runTransactionFor(aggregate: A): DispatchOutcome {
        val tx = startTransaction(aggregate)
        val outcome = invokeDispatcher(aggregate)
        tx.commitIfActive()
        // Record the produced events as the aggregate's uncommitted history right after the
        // transaction commits (success only) — so a rolled-back dispatch leaves nothing to store.
        if (outcome.hasSuccess() && outcome.success.hasEvents()) {
            aggregate.recordEvents(outcome.success.producedEvents.eventList)
        }
        return outcome
    }

    private fun storeAndPost(aggregate: A, outcome: DispatchOutcome) {
        val success = outcome.success
        val withEvents = success.hasEvents()
        // Store when the dispatch emitted events (to journal them) or changed the business state
        // or lifecycle flags. The latter covers a zero-event, state-only reaction, which the
        // former (events-only) gate would have silently dropped.
        if (withEvents || aggregate.changed()) {
            onModified(aggregate)
        }
        if (withEvents) {
            val events = success.producedEvents.eventList
            post(events)
        } else if (success.hasRejection()) {
            post(success.rejection)
        } else {
            onEmptyResult(aggregate)
        }
        afterDispatched(aggregate.id)
    }

    private fun post(events: Collection<Event>) {
        repository().postEvents(events)
    }

    private fun post(event: Event) {
        post(ImmutableList.of(event))
    }

    private fun loadOrCreate(aggregateId: I): A = repository().loadOrCreate(aggregateId)

    private fun startTransaction(aggregate: A): AggregateTransaction<I, *, *> {
        val tx = AggregateTransaction.start(aggregate)
        val listener: TransactionListener<I> =
            EntityLifecycleMonitor.newInstance(repository(), aggregate.id)
        tx.setListener(listener)
        return tx
    }

    final override fun onModified(entity: A) {
        repository().store(entity)
    }

    final override fun isModified(aggregate: A): Boolean =
        aggregate.changed() || aggregate.hasUncommittedEvents()

    // The repository of an aggregate endpoint is always an `AggregateRepository`.
    @Suppress("UNCHECKED_CAST")
    final override fun repository(): AggregateRepository<I, A, *> =
        super.repository() as AggregateRepository<I, A, *>
}
