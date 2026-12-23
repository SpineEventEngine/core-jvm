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

package io.spine.server.stand

import io.spine.client.EntityStateUpdate
import io.spine.client.SubscriptionUpdate
import io.spine.client.SubscriptionUpdate.UpdateCase.ENTITY_UPDATES
import io.spine.client.SubscriptionUpdate.UpdateCase.EVENT_UPDATES
import io.spine.client.SubscriptionUpdate.UpdateCase.UPDATE_NOT_SET
import io.spine.core.EventContext
import io.spine.server.type.EventEnvelope
import io.spine.validation.NonValidated

/**
 * Applies [read-side filters][ReadSideFilter] to the updates of a subscription, and passes
 * what is left of them to a [SubscriptionCallback].
 *
 * It accepts an update together with the event that brings it, because an update has only
 * the message of the event, and a filter may need the [context][ReadSideContext.eventContext]
 * of the event too.
 *
 * An entity state that a filter removes turns into the update telling that the entity
 * matches the subscription no more, so that a subscriber who has an earlier state drops it.
 * An event message that a filter removes is left out, and an update with no messages left
 * is not passed.
 *
 * If a filter throws, [accept] throws, and the update is not passed.
 *
 * @param delegate The callback to pass the filtered updates to.
 * @param filters The filters to apply.
 */
internal class FilteringCallback(
    private val delegate: SubscriptionCallback,
    private val filters: ReadSideFilters
) {

    /**
     * Filters the given update, and passes the result to the callback.
     *
     * @param update The update to filter.
     * @param event The event that brings the update.
     */
    fun accept(update: SubscriptionUpdate, event: EventEnvelope) {
        if (filters.isEmpty) {
            delegate.accept(update)
            return
        }
        val operation = ReadSideOperation.SubscriptionDelivery(update.subscription)
        val filtered = when (update.updateCase) {
            ENTITY_UPDATES -> withEntityUpdates(update, operation)
            EVENT_UPDATES -> withEventUpdates(
                update = update,
                operation = operation,
                eventContext = event.context()
            )
            UPDATE_NOT_SET -> update
        }
        if (filtered != null) {
            delegate.accept(filtered)
        }
    }

    /**
     * Filters the entity states of the given update.
     *
     * @return The given update if the filters changed nothing, or its copy with
     *   the filtered states.
     */
    private fun withEntityUpdates(
        update: SubscriptionUpdate,
        operation: ReadSideOperation
    ): @NonValidated SubscriptionUpdate {
        val updates = update.entityUpdates.updateList
        val filtered = updates.map { filtered(it, operation) }
        if (filtered.sameAs(updates)) {
            return update
        }
        val entityUpdates = update.entityUpdates.toBuilder()
            .clearUpdate()
            .addAllUpdate(filtered)
            .buildPartial()
        return update.toBuilder()
            .setEntityUpdates(entityUpdates)
            .buildPartial()
    }

    /**
     * Filters the entity state of the given update, if it has one.
     *
     * @return The given update if the filters changed nothing, its copy with the changed
     *   state, or the update telling that the entity matches no more if a filter removed
     *   the state.
     */
    private fun filtered(
        update: EntityStateUpdate,
        operation: ReadSideOperation
    ): @NonValidated EntityStateUpdate {
        if (!update.hasState()) {
            return update
        }
        val state = update.state
        val result = filters.applyToPacked(
            packed = state,
            operation = operation,
            eventContext = null
        )
        return when {
            result === state -> update
            result == null -> update.toBuilder()
                .setNoLongerMatching(true)
                .buildPartial()
            else -> update.toBuilder()
                .setState(result)
                .buildPartial()
        }
    }

    /**
     * Filters the event messages of the given update.
     *
     * @return The given update if the filters changed nothing, its copy with the messages
     *   that are left, or `null` if no messages are left.
     */
    private fun withEventUpdates(
        update: SubscriptionUpdate,
        operation: ReadSideOperation,
        eventContext: EventContext
    ): @NonValidated SubscriptionUpdate? {
        val messages = update.eventUpdates.messageList
        val kept = messages.mapNotNull {
            filters.applyToPacked(packed = it, operation = operation, eventContext = eventContext)
        }
        return when {
            kept.sameAs(messages) -> update
            kept.isEmpty() -> null
            else -> {
                val eventUpdates = update.eventUpdates.toBuilder()
                    .clearMessage()
                    .addAllMessage(kept)
                    .buildPartial()
                update.toBuilder()
                    .setEventUpdates(eventUpdates)
                    .buildPartial()
            }
        }
    }
}
