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

package io.spine.server.projection

import com.google.errorprone.annotations.CanIgnoreReturnValue
import io.spine.base.ProjectionState
import io.spine.server.delivery.EventEndpoint
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.EntityLifecycleMonitor
import io.spine.server.entity.EntityMessageEndpoint
import io.spine.server.entity.Repository
import io.spine.server.entity.TransactionListener
import io.spine.server.type.EventEnvelope

/**
 * Dispatches an event to projections.
 *
 * @param I The type of IDs of projections.
 * @param P The type of projections.
 * @param S The type of projection states.
 */
internal open class ProjectionEndpoint<I : Any,
                                       P : Projection<I, S, *>,
                                       S : ProjectionState<I>>
protected constructor(
    repository: Repository<I, P>,
    event: EventEnvelope
) : EntityMessageEndpoint<I, P, EventEnvelope>(repository, event),
    EventEndpoint<I> {

    // The repository of a projection endpoint is always a `ProjectionRepository`.
    @Suppress("UNCHECKED_CAST")
    override fun repository(): ProjectionRepository<I, P, *> =
        super.repository() as ProjectionRepository<I, P, *>

    override fun performDispatch(entityId: I): DispatchOutcome {
        val repository = repository()
        val projection = repository.findOrCreateProjection(entityId)
        val outcome = runTransactionFor(projection)
        store(projection)
        return outcome
    }

    override fun afterDispatched(entityId: I) {
        repository().lifecycleOf(entityId)
            .onDispatchEventToSubscriber(envelope().outerObject())
    }

    protected open fun runTransactionFor(projection: P): DispatchOutcome {
        val tx = ProjectionTransaction.start(projection)
        val listener: TransactionListener<I> =
            EntityLifecycleMonitor.newInstance(repository(), projection.id)
        tx.setListener(listener)
        val outcome = invokeDispatcher(projection)
        tx.commitIfActive()
        if (outcome.hasSuccess()) {
            afterDispatched(projection.id)
        } else if (outcome.hasError()) {
            val error = outcome.error
            repository().lifecycleOf(projection.id)
                .onDispatchingFailed(envelope(), error)
        }
        return outcome
    }

    @CanIgnoreReturnValue
    override fun invokeDispatcher(projection: P): DispatchOutcome =
        projection.play(envelope().outerObject())

    override fun isModified(projection: P): Boolean = projection.changed()

    override fun onModified(projection: P) {
        repository().store(projection)
    }

    /**
     * Does nothing since a state of a projection should not necessarily
     * be updated upon execution of a [subscriber][io.spine.core.Subscribe] method.
     */
    override fun onEmptyResult(entity: P) {
        // Do nothing.
    }

    companion object {

        /**
         * Creates a new endpoint dispatching the given event to the projections
         * of the given repository.
         */
        internal fun <I : Any, P : Projection<I, S, *>, S : ProjectionState<I>> of(
            repository: ProjectionRepository<I, P, *>,
            event: EventEnvelope
        ): ProjectionEndpoint<I, P, S> = ProjectionEndpoint(repository, event)
    }
}
