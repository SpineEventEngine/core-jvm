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

package io.spine.server.query

import io.spine.base.EntityState
import io.spine.core.ActorContext
import io.spine.query.EntityQuery

/**
 * Tells an [AppQueryHandler] who runs the Application Query, and reads entity states for
 * the handler.
 */
public interface AppQueryContext {

    /**
     * The actor context of the Application Query: who asks, on behalf of which tenant, and
     * when the request was made.
     */
    public val actorContext: ActorContext

    /**
     * Reads the entity states that match the given query.
     *
     * The read is made for the actor and the tenant of the Application Query. It passes
     * the checks of a query that a client sends:
     *
     *  - A Bounded Context of the application must serve the state type to clients.
     *    A type that is internal to the server, or that no context serves, is refused.
     *  - The Application Query must have a tenant if the context is multi-tenant, and no
     *    tenant if the context is single-tenant.
     *  - The states pass the [read-side filters][io.spine.server.stand.ReadSideFilter] of
     *    the context.
     *
     * The read-side filters of the application do not get the states. They get the response
     * of the Application Query.
     *
     * @param S The type of the entity states.
     * @param query Tells which states to read.
     * @return The states that the reader may see.
     * @throws RefusedReadException If the read does not pass the checks, or fails.
     */
    public fun <S : EntityState<*>> run(query: EntityQuery<*, S, *>): List<S>
}
