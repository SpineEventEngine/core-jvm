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

import com.google.errorprone.annotations.CanIgnoreReturnValue
import io.spine.annotation.VisibleForTesting
import io.spine.base.EventMessage
import io.spine.core.EventContext
import io.spine.server.route.EventRoute.Companion.withId
import io.spine.system.server.event.EntityStateChanged

/**
 * A [routing schema][MessageRouting] for events.
 *
 * Events are typically delivered to multiple entities,
 * following the [multicast][Multicast] strategy.
 * The `EventRouting` schema contains entries that implement the [EventRoute] interface,
 * a functional type that returns a set of entity identifiers of type [I].
 *
 * Routing functions for events can also follow a [unicast][Unicast] strategy,
 * where an event is routed to a single entity.
 * Such routes can be added using [unicast] functions.
 * These functions adapt their arguments to the [EventRoute] interface.
 *
 * ## Default event route
 *
 * By default, the `EventRouting` schema uses the producer's ID from
 * the [EventContext][EventContext.getProducerId] to determine the route.
 * This behavior is specified when `EventRouting` is [created][withDefaultByProducerIdOrFirstField]
 * by a repository.
 *
 * To override the default routing, use [replaceDefault] in
 * the `setupEventRouting` method of the corresponding repository class.
 * One option for an alternative default route is [EventRoute.byFirstMessageField].
 *
 * ## Adding custom routes
 *
 * Custom routes can be added using [route] functions that accept [EventRoute] implementations.
 * If an event should be routed to a single entity taking the event message or its context,
 * use the [unicast] functions.
 *
 * ## Routing events with a common interface
 *
 * Routing entries can be defined for both specific event classes and interfaces.
 * If you need to route events for both classes and their implemented interfaces,
 * define interface routes *after* entries for specific classes:
 *
 * ```kotlin
 * routing.route<MyEventClass> { event, context -> ... }
 *        .route<AnotherEvent> { event -> ... }
 *        .route<MyInterface> { event, context -> ... }
 *        .route<MySuperInterface> { event -> ... }
 * ```
 *
 * Additionally, define entries for interfaces starting with more specific interfaces before
 * their super-interfaces. If this order is not followed, calling [route] or [unicast] will
 * result in an `IllegalStateException`.
 *
 * @param I The type of entity IDs to which events are routed.
 * @param defaultRoute The fallback route to use when no custom route is provided
 *   via [route] or [invoke].
 */
@Suppress("TooManyFunctions") // We want both inline and Java versions of the methods.
public class EventRouting<I : Any> private constructor(
    defaultRoute: EventRoute<I, EventMessage>
) : MulticastRouting<
        I,
        EventMessage,
        EventContext,
        Set<I>,
        EventRouting<I>
        >(defaultRoute), EventRoute<I, EventMessage> {

    override fun self(): EventRouting<I> = this

    override fun <E : EventMessage> createUnicastRoute(
        via: (E) -> I
    ): EventRoute<I, E> = EventRoute { e, _ -> withId(via(e)) }

    override fun <E : EventMessage> createUnicastRoute(
        via: (E, EventContext) -> I
    ): EventRoute<I, E> = EventRoute { e, c -> withId(via(e, c)) }

    /**
     * Sets a custom routing schema for entity state updates.
     *
     * @param routing The routing schema for entity state updates.
     * @return `this` to allow chained calls when configuring the routing.
     * @throws IllegalStateException if a route for [EntityStateChanged] is already set.
     */
    @CanIgnoreReturnValue
    public fun routeStateUpdates(routing: StateUpdateRouting<I>): EventRouting<I> =
        route(EntityStateChanged::class.java, routing.eventRoute())

    /**
     * Obtains a route for the passed event class.
     *
     * @param E The type of the event message.
     * @return optionally available route.
     */
    public inline fun <reified E : EventMessage> find(): EventRoute<I, E>? =
        find(E::class.java)

    /**
     * Obtains a route for the passed event class.
     *
     * @param cls The class of the event messages.
     * @param E The type of the event message.
     * @return optionally available route.
     */
    public override fun <E : EventMessage> find(cls: Class<E>): EventRoute<I, E>? =
        super.find(cls) as EventRoute<I, E>?

    public companion object {

        /**
         * Creates a new event routing with the passed default route.
         *
         * @param defaultRoute The default route.
         * @param I The type of entity identifiers returned by the given routing.
         * @return new routing instance.
         */
        @JvmStatic
        @VisibleForTesting
        public fun <I : Any> withDefault(
            defaultRoute: EventRoute<I, EventMessage>
        ): EventRouting<I> = EventRouting(defaultRoute)

        /**
         * Creates a new event routing with the default one by event producer ID.
         *
         * @see withDefault
         * @see EventRoute.byProducerId
         */
        @Deprecated(
            "A repository creates its event routing itself. To route events by producer IDs," +
                    " call `replaceDefault(EventRoute.byProducerId())` in the" +
                    " `setupEventRouting()` method of the repository."
        )
        @JvmStatic
        public fun <I : Any> withDefaultByProducerId(): EventRouting<I> =
            EventRouting(EventRoute.byProducerId())

        /**
         * Creates a new event routing that attempts to route by producer ID first,
         * and if that's not available, falls back to routing by the first message field.
         *
         * @param idClass The class of entity identifiers to which events will be routed.
         * @param I The type of entity identifiers returned by the routing.
         * @return new routing instance with the combined producer ID and
         *   first field routing strategy.
         * @see EventRoute.byProducerId
         * @see EventRoute.byFirstMessageField
         */
        @JvmStatic
        public fun <I : Any> withDefaultByProducerIdOrFirstField(
            idClass: Class<I>
        ): EventRouting<I> = EventRouting(EventRoute.byProducerIdOrFirstField(idClass))
    }
}
