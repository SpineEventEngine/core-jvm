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

import com.google.protobuf.Message
import io.spine.client.AppQuery
import io.spine.core.ActorContext
import io.spine.core.BoundedContextName
import io.spine.core.EventContext

/**
 * Tells a [ReadSideFilter] about the read that returns the filtered message, and about
 * the place of the message in what the read returns.
 */
public interface ReadSideContext {

    /**
     * The query, the subscription, or the Application Query that returns the message.
     */
    public val operation: ReadSideOperation

    /**
     * The actor context of the [operation]: who reads, on behalf of which tenant, and when
     * the request was made.
     */
    public val actorContext: ActorContext
        get() = operation.actorContext

    /**
     * The Application Query whose handler reads the message, or `null` if the read is not
     * a read of such a handler.
     *
     * For the response of an Application Query the property is `null` too:
     * the [operation] is the Application Query itself.
     */
    public val enclosingAppQuery: AppQuery?
        get() = (operation as? ReadSideOperation.QueryExecution)?.enclosingAppQuery

    /**
     * The name of the Bounded Context that supplies the message, or `null` if no single
     * context does, or the name is not known.
     *
     * No single context supplies the response of an Application Query: its handler may
     * read from several contexts.
     */
    public val producingContext: BoundedContextName?

    /**
     * The context of the event whose event message goes to a subscriber, or `null` if
     * the read does not return an event message.
     *
     * If the filtered message is held by an event message, the property is the context of
     * the same event. The property is `null` for the state of an entity, and for the response
     * of an Application Query.
     *
     * The subscriber gets only the event message, not this context.
     */
    public val eventContext: EventContext?

    /**
     * The message that holds the filtered one, or `null` if the read returns the filtered
     * message itself.
     *
     * The parent is given as the filters of its own type left it, and before the messages
     * that it holds are filtered.
     */
    public val parent: Message?

    /**
     * The place of the filtered message in its [parent], or `null` if there is no parent.
     */
    public val field: ReadSideField?
}
