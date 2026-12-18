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

import io.spine.core.Signal
import io.spine.core.SignalId
import io.spine.server.dispatch.DispatchOutcome

/**
 * A phase that dispatches an event to the entity in transaction.
 *
 * @param I The type of entity ID.
 * @param E The type of the entity.
 * @param transaction The transaction the phase is propagated in.
 * @param dispatch The event dispatch task performed by the phase.
 * @param increment The strategy for advancing the entity version.
 */
internal class EventDispatchingPhase<I : Any, E : TransactionalEntity<I, *, *>>(
    transaction: Transaction<I, *, *, *>,
    private val dispatch: EventDispatch<I, E>,
    increment: VersionIncrement
) : Phase<I>(transaction, increment) {

    override fun performDispatch(): DispatchOutcome = dispatch.perform()

    override fun entityId(): I = dispatch.entity().id()

    override fun messageId(): SignalId = dispatch.event().id()

    override fun signal(): Signal<*, *, *> = dispatch.event().outerObject()
}
