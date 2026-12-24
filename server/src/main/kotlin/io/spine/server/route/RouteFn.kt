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

import io.spine.base.Routable
import io.spine.core.SignalContext

/**
 * A common interface for routing functions for calculating identifiers of entities to which
 * a message should be delivered taking the message and its context.
 *
 * Routing functions serve as entries in a [MessageRouting] used by
 * a [repository][io.spine.server.entity.Repository] for delivering the message to
 * entities with the identifier(s) returned by the function.
 *
 * @param M The type of the routed messages.
 * @param C The type of message context.
 * @param R The type of the route function result. Could be one ID type or a set of IDs.
 *
 * @see Unicast
 * @see Multicast
 */
public fun interface RouteFn<M : Routable, C : SignalContext, R : Any> {

    /**
     * Obtains entity ID(s) from the passed message and its context.
     *
     * @param message The message to route.
     * @param context The context of the message.
     * @return identifier(s) of the target entities.
     */
    public operator fun invoke(message: M, context: C): R
}
