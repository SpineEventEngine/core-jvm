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
import io.spine.server.type.EventEnvelope

/**
 * A dispatch of the event to the appropriate handler of an entity.
 *
 * Unlike the [DispatchCommand], this class is a simple wrapper around the
 * function that performs an actual event dispatch.
 *
 * @param I The type of entity ID.
 * @param E The type of entity.
 * @param dispatchFunction The function that performs the dispatch operation.
 * @param entity The entity to which the event is dispatched.
 * @param event The dispatched event.
 */
internal class EventDispatch<I : Any, E : TransactionalEntity<I, *, *>>(
    private val dispatchFunction: (E, EventEnvelope) -> DispatchOutcome,
    private val entity: E,
    private val event: EventEnvelope
) {

    /**
     * Executes the dispatch operation, returning its result.
     */
    fun perform(): DispatchOutcome = dispatchFunction(entity, event)

    /**
     * Returns the entity to which the event is dispatched.
     */
    fun entity(): E = entity

    /**
     * Returns the dispatched event.
     */
    fun event(): EventEnvelope = event
}
