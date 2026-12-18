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

import io.spine.server.delivery.CommandEndpoint
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.DispatchCommand.Companion.operationFor
import io.spine.server.type.CommandEnvelope

/**
 * Dispatches a command to process managers.
 *
 * @param I The type of process manager IDs.
 * @param P The type of process managers.
 */
internal open class PmCommandEndpoint<I : Any, P : ProcessManager<I, *, *>>
protected constructor(
    repository: ProcessManagerRepository<I, P, *>,
    cmd: CommandEnvelope
) : PmEndpoint<I, P, CommandEnvelope>(repository, cmd),
    CommandEndpoint<I> {

    override fun afterDispatched(entityId: I) {
        repository().lifecycleOf(entityId)
            .onDispatchCommand(envelope().command())
    }

    @Suppress("UNCHECKED_CAST") // The transaction wraps this process manager; the cast is safe.
    override fun invokeDispatcher(processManager: P): DispatchOutcome {
        val lifecycle = repository().lifecycleOf(processManager.id)
        val dispatch = operationFor(lifecycle, processManager, envelope())
        val tx = processManager.activeTransaction() as PmTransaction<I, *, *>
        return tx.perform(dispatch)
    }

    /**
     * Does nothing since a state of a process manager should not be necessarily
     * updated during the command handling.
     */
    override fun onEmptyResult(processManager: P) {
        // Do nothing.
    }

    companion object {

        /**
         * Creates a new endpoint dispatching the given command to the process managers
         * of the given repository.
         */
        fun <I : Any, P : ProcessManager<I, *, *>> of(
            repository: ProcessManagerRepository<I, P, *>,
            cmd: CommandEnvelope
        ): PmCommandEndpoint<I, P> = PmCommandEndpoint(repository, cmd)
    }
}
