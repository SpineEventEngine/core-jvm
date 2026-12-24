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

import io.spine.server.delivery.CommandEndpoint
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.DispatchCommand.Companion.operationFor
import io.spine.server.type.CommandEnvelope
import io.spine.type.sourceName
import io.spine.util.Exceptions.newIllegalStateException

/**
 * Dispatches commands to aggregates of the associated `AggregateRepository`.
 *
 * @param I The type of the aggregate IDs.
 * @param A The type of the aggregates managed by the parent repository.
 */
internal class AggregateCommandEndpoint<I : Any, A : Aggregate<I, *, *>>(
    repo: AggregateRepository<I, A, *>,
    command: CommandEnvelope
) : AggregateEndpoint<I, A, CommandEnvelope>(repo, command),
    CommandEndpoint<I> {

    @Suppress("UNCHECKED_CAST") // The transaction wraps this aggregate; the cast is safe.
    override fun invokeDispatcher(aggregate: A): DispatchOutcome {
        val lifecycle = repository().lifecycleOf(aggregate.id)
        val dispatch = operationFor(lifecycle, aggregate, envelope())
        val tx = aggregate.activeTransaction() as AggregateTransaction<I, *, *>
        return tx.perform(dispatch)
    }

    override fun afterDispatched(entityId: I) {
        repository().lifecycleOf(entityId)
            .onDispatchCommand(envelope().command())
    }

    /**
     * Throws [IllegalStateException] with the message containing details of the aggregate
     * and the command in response to which the aggregate generated an empty set of
     * event messages.
     *
     * @throws IllegalStateException Always.
     */
    override fun onEmptyResult(aggregate: A) {
        val cmd = envelope()
        val entityId = aggregate.idAsString()
        val entityClass = aggregate.javaClass.sourceName()
        val commandId = cmd.id().value()
        val commandClass = cmd.messageClass()
        throw newIllegalStateException(
            "The aggregate (class: %s, ID: %s) produced empty response for " +
                    "the command (class: %s, ID: %s).",
            entityClass,
            entityId,
            commandClass,
            commandId
        )
    }
}
