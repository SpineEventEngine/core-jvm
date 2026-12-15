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

package io.spine.server.integration

import com.google.common.collect.ImmutableSet
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.publishedToRemote
import io.spine.server.entity.model.StateClass
import io.spine.server.event.EventDispatcher
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.server.type.typeNameIn
import io.spine.system.server.event.EntityStateChanged
import io.spine.type.TypeName

/**
 * A subscriber to the local `EventBus`, which publishes the updates of the entities
 * of one state type to a remote channel.
 *
 * Other Bounded Contexts ask for the updates of an entity state by the state type, through
 * the [configuration messages][ExternalEventsWanted] received by the associated
 * instance of `IntegrationBroker`. The updates are [EntityStateChanged] events,
 * posted by the System context of the context that serves the entity. The publisher passes
 * on only the updates of its state type, so that a context gets only the updates it asked for.
 *
 * @param broker The broker that publishes the updates.
 * @param state The class of the entity state whose updates the publisher passes on.
 */
internal class StateUpdatePublisher(
    private val broker: IntegrationBroker,
    private val state: StateClass<*>
) : EventDispatcher {

    private val stateType: TypeName = TypeName.of(state.value())

    override fun messageClasses(): ImmutableSet<EventClass> = updateEvents

    /**
     * Tells if the passed event is an update of an entity of the state type
     * of this publisher.
     */
    override fun canDispatch(envelope: EventEnvelope): Boolean {
        val update = envelope.message() as? EntityStateChanged ?: return false
        return typeNameIn(update.entity.typeUrl) == stateType
    }

    override fun dispatch(envelope: EventEnvelope): DispatchOutcome {
        broker.publishUpdate(envelope, state)
        return publishedToRemote(envelope)
    }

    /**
     * Returns `false`.
     *
     * The publisher passes to other contexts only the updates posted in its own context,
     * so that they do not travel back and forth between the contexts.
     */
    override fun takesEventsOfOtherContexts(): Boolean = false

    override fun equals(other: Any?): Boolean =
        this === other || (other is StateUpdatePublisher && state == other.state)

    override fun hashCode(): Int = state.hashCode()

    private companion object {

        /**
         * The class of the events that carry the updates of entity states.
         */
        val updateEvents: ImmutableSet<EventClass> = ImmutableSet.of(StateClass.updateEvent())
    }
}
