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

import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.type.EventEnvelope

/**
 * Dispatches an event to aggregates of the associated `AggregateRepository`.
 *
 * @param I The type of the aggregate IDs.
 * @param A The type of the aggregates.
 *
 * @see io.spine.server.event.React
 */
internal class AggregateEventReactionEndpoint<I : Any, A : Aggregate<I, *, *>>(
    repo: AggregateRepository<I, A, *>,
    event: EventEnvelope
) : AggregateEventEndpoint<I, A>(repo, event) {

    @Suppress("UNCHECKED_CAST") // The transaction wraps this aggregate; the cast is safe.
    override fun invokeDispatcher(aggregate: A): DispatchOutcome {
        val tx = aggregate.activeTransaction() as AggregateTransaction<I, *, *>
        return tx.dispatchEvent(envelope())
    }

    override fun afterDispatched(entityId: I) {
        repository().lifecycleOf(entityId)
            .onDispatchEventToReactor(envelope().outerObject())
    }

    /**
     * Does nothing since a state of an aggregate should not be necessarily
     * updated upon reacting on an event.
     */
    override fun onEmptyResult(aggregate: A) {
        // Do nothing.
    }
}
