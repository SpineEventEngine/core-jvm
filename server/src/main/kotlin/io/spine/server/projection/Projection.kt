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

package io.spine.server.projection

import io.spine.base.ProjectionState
import io.spine.core.Event
import io.spine.core.Subscribe
import io.spine.logging.WithLogging
import io.spine.server.dispatch.BatchDispatchOutcome
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.ignored
import io.spine.server.entity.EventPlayer
import io.spine.server.entity.TransactionalEntity
import io.spine.server.event.EventSubscriber
import io.spine.server.model.Receptors
import io.spine.server.projection.model.ProjectionClass
import io.spine.server.projection.model.ProjectionClass.asProjectionClass
import io.spine.server.type.EventEnvelope
import io.spine.validation.ValidatingBuilder

/**
 * A `Projection` holds a structural representation of data extracted from a stream of events.
 *
 * The process of projecting the event stream into data we collect is performed
 * by event subscribers for the events of interest. These event handlers are implemented
 * in the classes extending this abstract class.
 *
 * Event subscribers are invoked by a [ProjectionRepository] that manages instances
 * of a stream projection class.
 *
 * @param I The type of the IDs.
 * @param M The type of the state objects holding projection data.
 * @param B The type of the builders for the projection state.
 */
@Receptors(Subscribe::class)
public abstract class Projection<I : Any,
                                 M : ProjectionState<I>,
                                 B : ValidatingBuilder<M>> :
    TransactionalEntity<I, M, B>,
    EventPlayer,
    EventSubscriber,
    WithLogging {

    /**
     * Creates a new instance.
     */
    protected constructor() : super()

    /**
     * Creates a new instance.
     *
     * @param id The ID for the new instance.
     */
    protected constructor(id: I) : super(id)

    override fun thisClass(): ProjectionClass<*> = super.thisClass() as ProjectionClass<*>

    final override fun modelClass(): ProjectionClass<*> = asProjectionClass(javaClass)

    /**
     * Obtains the builder of the projection state, re-exposing the inherited
     * method to the subscriber methods of this projection.
     */
    final override fun builder(): B = super.builder()

    override fun missingTxMessage(): String =
        "Projection modification is not available this way. " +
                "Please modify the state from an event subscribing method."

    /**
     * Dispatches the given event to the subscriber method of this projection.
     *
     * If no subscriber method accepts the event, for example, because the
     * [field filter][io.spine.core.Where] of each subscriber method for this type of event
     * rejects it, the projection ignores the event. The returned outcome says that the event
     * was ignored, and the projection stays unchanged.
     */
    @JvmName("apply") // Keeps the JVM name for the Java `ProjectionTransaction` caller.
    internal fun apply(event: EventEnvelope): DispatchOutcome =
        thisClass().subscriberOf(event)
            .map { method -> method.invoke(this, event) }
            .orElseGet { ignore(event) }

    /**
     * Ignores the event that no subscriber method of this projection accepts.
     *
     * Logs the event at the debug level, unless it is an update of an entity state.
     * Every state subscriber method accepts `EntityStateChanged` of one entity type only,
     * so the updates of other types are not logged, as with standalone subscribers.
     */
    private fun ignore(event: EventEnvelope): DispatchOutcome {
        if (!event.isEntityStateUpdate) {
            atDebug.log {
                "The projection `${thisClass()}` filtered out and ignored the" +
                        " event `${event.messageClass()}` with ID `${event.id().value()}`."
            }
        }
        return ignored(thisClass(), event)
    }

    override fun play(events: Iterable<Event>): BatchDispatchOutcome {
        val eventPlayer = EventPlayer.forTransactionOf(this)
        return eventPlayer.play(events)
    }

    public companion object {

        /**
         * Plays events on the projection.
         *
         * Unlike [play], this method opens the [transaction][ProjectionTransaction]
         * before events are played and closes it after.
         *
         * @return `true` if the projection state was changed as the result of playing
         *   the events.
         */
        internal fun playOn(projection: Projection<*, *, *>, events: Iterable<Event>): Boolean {
            val tx = ProjectionTransaction.start(projection)
            projection.play(events)
            tx.commitIfActive()
            return projection.changed()
        }
    }
}
