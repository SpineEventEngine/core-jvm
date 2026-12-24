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

import io.spine.server.delivery.EventEndpoint
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.type.EventEnvelope

/**
 * Dispatches an event to reacting process managers.
 *
 * @param I The type of process manager IDs.
 * @param P The type of process managers.
 */
internal open class PmEventEndpoint<I : Any, P : ProcessManager<I, *, *>>
protected constructor(
    repository: ProcessManagerRepository<I, P, *>,
    event: EventEnvelope
) : PmEndpoint<I, P, EventEnvelope>(repository, event),
    EventEndpoint<I> {

    override fun afterDispatched(entityId: I) {
        repository().lifecycleOf(entityId)
            .onDispatchEventToReactor(envelope().outerObject())
    }

    @Suppress("UNCHECKED_CAST") // The transaction wraps this process manager; the cast is safe.
    override fun invokeDispatcher(processManager: P): DispatchOutcome {
        val tx = processManager.activeTransaction() as PmTransaction<I, *, *>
        return tx.dispatchEvent(envelope())
    }

    /**
     * Does nothing since a state of a process manager should not be necessarily
     * updated upon reacting on an event.
     */
    override fun onEmptyResult(pm: P) {
        // Do nothing.
    }

    companion object {

        /**
         * Creates a new endpoint dispatching the given event to the process managers
         * of the given repository.
         */
        fun <I : Any, P : ProcessManager<I, *, *>> of(
            repository: ProcessManagerRepository<I, P, *>,
            event: EventEnvelope
        ): PmEventEndpoint<I, P> = PmEventEndpoint(repository, event)
    }
}
