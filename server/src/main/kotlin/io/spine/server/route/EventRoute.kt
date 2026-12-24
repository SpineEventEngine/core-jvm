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

package io.spine.server.route

import com.google.common.collect.ImmutableSet
import io.spine.base.EventMessage
import io.spine.core.EventContext

/**
 * Obtains a set of entity IDs for which to deliver an event.
 *
 * @param I The type of entity IDs.
 * @param M The type of event message from which to get the IDs.
 */
public fun interface EventRoute<I : Any, M : EventMessage> : Multicast<I, M, EventContext> {

    public companion object {

        /**
         * Creates an event route that obtains the ID of the event producer from
         * an [EventContext] and returns it as a sole element of the returned route.
         *
         * @param I The type of the entity IDs to which the event would be routed.
         * @return new route.
         */
        @JvmStatic
        public fun <I : Any> byProducerId(): EventRoute<I, EventMessage> = ByProducerId()

        /**
         * Creates an event route that obtains target entity ID from an event message and
         * returns it as a sole element of the returned [EventRoute].
         *
         * @param I The type of the IDs of entities to which the event would be routed.
         * @param idClass The class of identifiers.
         * @return new route.
         */
        @JvmStatic
        public fun <I : Any, E : EventMessage> byFirstMessageField(
            idClass: Class<I>,
            eventClass: Class<E>
        ): EventRoute<I, E> = ByFirstEventField(idClass, eventClass)


        /**
         * Creates an event route that obtains target entity ID from an event message and
         * returns it as a sole element of the returned [EventRoute].
         *
         * @param I The type of the IDs of entities to which the event would be routed.
         * @param idClass The class of identifiers.
         * @return new route that routes events based on the first matching ID field.
         */
        @JvmStatic
        public fun <I : Any> byFirstMessageField(
            idClass: Class<I>
        ): EventRoute<I, EventMessage> = byFirstMessageField(idClass, EventMessage::class.java)


        /**
         * Creates an event route that first attempts to obtain the ID from the event producer,
         * and if that's not available, falls back to obtaining it from the first matching ID field
         * in the event message.
         *
         * @param I The type of the IDs of entities to which the event would be routed.
         * @param idClass The class of identifiers.
         * @return new route that combines producer ID and first field routing strategies.
         * @see byProducerId
         * @see byFirstMessageField
         */
        @JvmStatic
        public fun <I : Any> byProducerIdOrFirstField(
            idClass: Class<I>
        ): EventRoute<I, EventMessage> =
            ByProducerIdOrFirstField(idClass)

        /**
         * Returns the empty immutable set.
         *
         * This is a convenience method for ignoring a type of messages when building
         * a routing schema in a repository.
         */
        @JvmStatic
        public fun <I : Any> noTargets(): Set<I> = ImmutableSet.of()

        /**
         * Creates an immutable singleton set with the given ID.
         *
         * This is a convenience method for customizing routing schemas when the target is
         * only one entity.
         */
        @JvmStatic
        public fun <I : Any> withId(id: I): Set<I> {
            return ImmutableSet.of(id)
        }
    }
}
