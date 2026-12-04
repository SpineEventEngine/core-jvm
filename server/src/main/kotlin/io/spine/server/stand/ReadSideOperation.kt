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

import io.spine.client.AppQuery
import io.spine.client.Query
import io.spine.client.Subscription
import io.spine.core.ActorContext

/**
 * A read that returns messages to a reader.
 *
 * A [ReadSideFilter] learns from it which request the filtered message answers.
 */
public sealed interface ReadSideOperation {

    /**
     * The actor context of the request that started the read.
     */
    public val actorContext: ActorContext

    /**
     * The execution of a query to the states of entities.
     *
     * The query comes from a client, from a process manager that reads the states
     * on behalf of the actor of the signal that it handles, or from the handler of
     * an Application Query, which reads the states on behalf of the actor of that query.
     *
     * @property query The executed query.
     * @property enclosingAppQuery The Application Query whose handler reads the states
     *   with the [query], or `null` if the query does not come from such a handler.
     */
    public class QueryExecution @JvmOverloads constructor(
        public val query: Query,
        public val enclosingAppQuery: AppQuery? = null
    ) : ReadSideOperation {

        /**
         * The actor context of the [query].
         */
        override val actorContext: ActorContext
            get() = query.context
    }

    /**
     * The delivery of an update to a subscription.
     *
     * @property subscription The subscription that gets the update.
     */
    public class SubscriptionDelivery(
        public val subscription: Subscription
    ) : ReadSideOperation {

        /**
         * The actor context of the topic of the [subscription].
         */
        override val actorContext: ActorContext
            get() = subscription.topic.context
    }

    /**
     * The execution of an Application Query.
     *
     * The read-side filters of an application get the response of the query with this
     * operation. The entity states that the handler of the query reads come with
     * a [QueryExecution] instead.
     *
     * @property appQuery The executed Application Query.
     */
    public class AppQueryExecution(public val appQuery: AppQuery) : ReadSideOperation {

        /**
         * The actor context of the [appQuery].
         */
        override val actorContext: ActorContext
            get() = appQuery.context
    }
}
