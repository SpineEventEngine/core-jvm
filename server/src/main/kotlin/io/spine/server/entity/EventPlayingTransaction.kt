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

import io.spine.annotation.Internal
import io.spine.annotation.VisibleForTesting
import io.spine.base.EntityState
import io.spine.core.Version
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.type.EventEnvelope
import io.spine.validation.ValidatingBuilder

/**
 * A transaction that supports event [playing][EventPlayer].
 *
 * @param I The type of entity IDs.
 * @param E The type of entity.
 * @param S The type of entity state.
 * @param B The type of a `ValidatingBuilder` for the entity state.
 */
@Internal
internal abstract class EventPlayingTransaction<I : Any,
                                              E : TransactionalEntity<I, S, B>,
                                              S : EntityState<I>,
                                              B : ValidatingBuilder<S>> :
    Transaction<I, E, S, B> {

    protected constructor(entity: E) : super(entity)

    protected constructor(entity: E, state: S, version: Version) : super(entity, state, version)

    /**
     * Applies the given event to the entity in transaction.
     */
    @VisibleForTesting
    public fun play(event: EventEnvelope): DispatchOutcome {
        val increment = createVersionIncrement(event)
        val dsp = EventDispatch(this::dispatch, entity, event)
        val phase = EventDispatchingPhase(this, dsp, increment)
        return propagate(phase)
    }

    /**
     * Dispatches the event message and its context to the given entity.
     *
     * This operation is always performed in scope of an active transaction.
     *
     * @param entity The entity to which the envelope is dispatched.
     * @param event The event to dispatch.
     */
    protected abstract fun dispatch(entity: E, event: EventEnvelope): DispatchOutcome

    /**
     * Creates a version increment for the entity based on the currently processed event.
     *
     * @param event The currently processed event.
     * @return The `VersionIncrement` to apply to the entity in transaction.
     */
    protected abstract fun createVersionIncrement(event: EventEnvelope): VersionIncrement
}
