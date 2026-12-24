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

import io.spine.annotation.Internal
import io.spine.annotation.VisibleForTesting
import io.spine.base.ProcessManagerState
import io.spine.core.Version
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.CommandDispatchingPhase
import io.spine.server.entity.DispatchCommand
import io.spine.server.entity.EventDispatch
import io.spine.server.entity.EventDispatchingPhase
import io.spine.server.entity.Transaction
import io.spine.server.entity.VersionIncrement
import io.spine.server.type.EventEnvelope
import io.spine.validation.ValidatingBuilder

/**
 * A transaction, within which [ProcessManager] instances are modified.
 *
 * @param I The type of process manager IDs.
 * @param S The type of process manager state.
 * @param B The type of `ValidatingBuilder` for the process manager state.
 */
@Internal
public open class PmTransaction<I : Any,
                               S : ProcessManagerState<I>,
                               B : ValidatingBuilder<S>> :
    Transaction<I, ProcessManager<I, S, B>, S, B> {

    @VisibleForTesting
    public constructor(processManager: ProcessManager<I, S, B>) : super(processManager)

    @VisibleForTesting
    public constructor(processManager: ProcessManager<I, S, B>, state: S, version: Version) :
        super(processManager, state, version)

    /**
     * Executes the given command dispatch for the current entity in transaction.
     *
     * @param dispatch The [DispatchCommand] task.
     * @return The events generated from the command dispatch.
     */
    internal fun perform(dispatch: DispatchCommand<I>): DispatchOutcome {
        val vi = createVersionIncrement()
        val phase = CommandDispatchingPhase(this, dispatch, vi)
        return propagate(phase)
    }

    /**
     * Dispatches the given event to the current entity in transaction.
     *
     * @param event The event to dispatch.
     * @return The events generated from the event dispatch.
     */
    internal fun dispatchEvent(event: EventEnvelope): DispatchOutcome {
        val phase = EventDispatchingPhase(this, createDispatch(event), createVersionIncrement())
        return propagate(phase)
    }

    private fun createDispatch(event: EventEnvelope): EventDispatch<I, ProcessManager<I, S, B>> =
        EventDispatch(this::dispatch, entity, event)

    private fun dispatch(pm: ProcessManager<I, S, B>, event: EventEnvelope): DispatchOutcome =
        pm.dispatchEventInTransaction(event)

    private fun createVersionIncrement(): VersionIncrement = VersionIncrement.sequentially(this)
}
