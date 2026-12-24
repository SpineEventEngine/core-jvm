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

package io.spine.server.entity

import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomeHandler
import io.spine.server.dispatch.Success
import io.spine.server.type.CommandEnvelope

/**
 * A command dispatch operation.
 *
 * Dispatches the given [command][CommandEnvelope] to the given
 * [entity][SignalDispatchingEntity] and triggers the [EntityLifecycle].
 *
 * @param I The type of entity ID.
 */
internal class DispatchCommand<I : Any> private constructor(
    private val lifecycle: EntityLifecycle,
    private val entity: SignalDispatchingEntity<I, *, *>,
    private val command: CommandEnvelope
) {

    /**
     * Performs the operation.
     *
     * First, the command is passed to the entity for dispatching.
     *
     * Then, depending on the command handling result, either
     * [EntityLifecycle.onCommandHandled] or [EntityLifecycle.onCommandRejected] callback
     * is triggered.
     *
     * @return The produced events, including the rejections thrown by the command
     *   assignee method.
     */
    fun perform(): DispatchOutcome =
        DispatchOutcomeHandler
            .from(entity.dispatchCommandInTransaction(command))
            .onRejection { rejection -> lifecycle.onCommandRejected(command.id(), rejection) }
            .onSuccess(::onCommandHandled)
            .handle()

    private fun onCommandHandled(success: Success) {
        if (!success.hasRejection()) {
            lifecycle.onCommandHandled(command.command())
        }
    }

    fun entity(): SignalDispatchingEntity<I, *, *> = entity

    fun command(): CommandEnvelope = command

    companion object {

        /**
         * Creates a new command dispatch operation.
         *
         * @param lifecycle The lifecycle of the entity receiving the command.
         * @param entity The entity to dispatch the command to.
         * @param command The command to dispatch.
         */
        fun <I : Any> operationFor(
            lifecycle: EntityLifecycle,
            entity: SignalDispatchingEntity<I, *, *>,
            command: CommandEnvelope
        ): DispatchCommand<I> = DispatchCommand(lifecycle, entity, command)
    }
}
