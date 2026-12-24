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
import io.spine.base.Routable
import io.spine.core.SignalContext

/**
 * An abstract base for routing schemas that route a message to potentially more than one entity.
 *
 * Some kinds of messages such as [EventMessage][io.spine.base.EventMessage]s or
 * [EntityState][io.spine.base.EntityState] messages can be dispatched to several entities.
 * This kind of routing is called [multicast][Multicast], and routing functions of such
 * schemas return a set of identifiers of the type [I].
 *
 * ## Unicast routing
 *
 * In some cases, a routing function returns only one identifier.
 * This class provides convenience methods called [unicast] that allow adapting
 * a function returning a single identifier to the general contract of the schema.
 *
 * ```kotlin
 * routing.route<MyMessage> { message, context -> ... }
 *        .unicast<AnotherMessage> { message, context -> ... }
 *        .unicast<YetAnother> { message -> ... }
 * ```
 * The class provides overloads of the [unicast] functions that accept
 * a message and its context, or only a message.
 */
public abstract class MulticastRouting<
        I : Any,
        M : Routable,
        C : SignalContext,
        R : Set<I>,
        S : MulticastRouting<I, M, C, R, S>>(
    defaultRoute: RouteFn<M, C, R>
) : MessageRouting<I, M, C, R, S>(defaultRoute) {

    /**
     * Adds a route for the messages with the given type [N].
     *
     * @param N The type of the message that descends from
     *   the super-interface [M] served by this routing schema.
     * @param via The route function to be used for this type of messages.
     * @return `this` to allow chained calls when configuring the routing.
     * @throws IllegalStateException if the route for this message class is already set either
     *   directly or via a super-interface.
     */
    @CanIgnoreReturnValue
    public inline fun <reified N : M> unicast(
        noinline via: (N, C) -> I
    ): S = unicast(N::class.java, via)

    /**
     * Adds a route for the messages with the given type [N].
     *
     * @param N The type of the message that descends from
     *   the super-interface [M] served by this routing schema.
     * @param via The route function to be used for this type of messages.
     * @return `this` to allow chained calls when configuring the routing.
     * @throws IllegalStateException if the route for this message class is already set either
     *   directly or via a super-interface.
     */
    @CanIgnoreReturnValue
    public inline fun <reified N : M> unicast(
        noinline via: (N) -> I
    ): S = unicast(N::class.java, via)

    /**
     * Adds a route for the messages with the given type [N].
     *
     * This is the Java version of `public inline fun` [unicast].
     *
     * @param N The type of the message that descends from
     *   the super-interface [M] served by this routing schema.
     * @param via The route function to be used for this type of messages.
     * @return `this` to allow chained calls when configuring the routing.
     * @throws IllegalStateException if the route for this message class is already set either
     *   directly or via a super-interface.
     */
    @CanIgnoreReturnValue
    public fun <N : M> unicast(
        msgType: Class<N>,
        via: (N, C) -> I
    ): S = route(msgType, createUnicastRoute(via))

    /**
     * Adds a route for the messages with the given type [N].
     *
     * This is the Java version of `public inline fun` [unicast].
     *
     * @param N The type of the message that descends from
     *   the super-interface [M] served by this routing schema.
     * @param via The route function to be used for this type of messages.
     * @return `this` to allow chained calls when configuring the routing.
     * @throws IllegalStateException if the route for this message class is already set either
     *   directly or via a super-interface.
     */
    @CanIgnoreReturnValue
    public fun <N : M> unicast(
        msgType: Class<N>,
        via: (N) -> I
    ): S = route(msgType, createUnicastRoute(via))

    /**
     * Adapt the single parameter function to [RouteFn] instance of the type
     * used by the descendant of this class.
     */
    protected abstract fun <N : M> createUnicastRoute(via: (N) -> I): RouteFn<N, C, R>

    /**
     * Adapts the function with two parameters to [RouteFn] instance of
     * the type used by the descendant of this class.
     */
    protected abstract fun <N : M> createUnicastRoute(via: (N, C) -> I): RouteFn<N, C, R>
}
