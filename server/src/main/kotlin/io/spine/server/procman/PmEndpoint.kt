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

import io.spine.base.Error
import io.spine.core.Event
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomeHandler
import io.spine.server.entity.EntityMessageEndpoint
import io.spine.server.type.SignalEnvelope

/**
 * Common base for message endpoints of Process Managers.
 *
 * @param I The type of process manager IDs.
 * @param P The type of process managers.
 * @param M The type of message envelopes processed by the endpoint.
 */
internal abstract class PmEndpoint<I : Any,
                                   P : ProcessManager<I, *, *>,
                                   M : SignalEnvelope<*, *, *>>(
    repository: ProcessManagerRepository<I, P, *>,
    envelope: M
) : EntityMessageEndpoint<I, P, M>(repository, envelope) {

    override fun isModified(processManager: P): Boolean =
        processManager.changed() || processManager.hasUncommittedEvents()

    override fun onModified(processManager: P) {
        repository().store(processManager)
    }

    // The repository of a process manager endpoint is always a `ProcessManagerRepository`.
    @Suppress("UNCHECKED_CAST")
    override fun repository(): ProcessManagerRepository<I, P, *> =
        super.repository() as ProcessManagerRepository<I, P, *>

    final override fun performDispatch(id: I): DispatchOutcome {
        val manager = repository().findOrCreateProcess(id)
        val outcome = runTransactionFor(manager)
        DispatchOutcomeHandler
            .from(outcome)
            .onSuccess { store(manager) }
            .onCommands { repository().postCommands(it) }
            .onEvents { repository().postEvents(it) }
            .onRejection { postRejection(it) }
            .afterSuccess { afterDispatched(id) }
            .onError { error -> dispatchingFailed(id, error) }
            .handle()
        return outcome
    }

    private fun dispatchingFailed(id: I, error: Error) {
        repository().lifecycleOf(id)
            .onDispatchingFailed(envelope(), error)
    }

    private fun postRejection(rejection: Event) {
        repository().postEvents(rejection.toSet())
    }

    /**
     * Opens a [PmTransaction] for the process manager, dispatches the message through it,
     * and commits.
     */
    protected open fun runTransactionFor(processManager: P): DispatchOutcome {
        val tx: PmTransaction<*, *, *> = repository().openTransactionFor(processManager)
        val outcome = invokeDispatcher(processManager)
        tx.commitIfActive()
        // Record the produced events as the process manager's uncommitted history right after
        // the transaction commits (success only), so that the repository journals them on
        // `store()`. A rolled-back dispatch leaves nothing to record.
        if (repository().isEventHistoryEnabled() &&
            outcome.hasSuccess() &&
            outcome.success.hasEvents()
        ) {
            processManager.recordEvents(outcome.success.producedEvents.eventList)
        }
        return outcome
    }
}
