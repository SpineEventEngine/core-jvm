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

import com.google.protobuf.Message
import io.spine.base.AppQueryMessage
import io.spine.reflect.GenericTypeIndex
import io.spine.server.model.sourceName
import io.spine.type.TypeName

/**
 * Executes the Application Queries of one type.
 *
 * An Application Query is a read that the application declares itself: the `Query` message
 * holds the request, and the `Response` message holds the answer. Both are nested in one
 * message of a file whose name ends with `queries.proto`. Please see [AppQueryMessage] for
 * the declaration.
 *
 * A handler gets the `Query`, reads the entity states that it needs, and returns
 * the `Response`. In Kotlin:
 * ```
 * class ReadBoardStatsHandler :
 *     AppQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response>() {
 *
 *     override fun execute(
 *         query: ReadBoardStats.Query,
 *         context: AppQueryContext
 *     ): ReadBoardStats.Response {
 *         val cards = context.run(Card.query().build())
 *         val users = context.run(ActiveUsers.query().build())
 *         return ReadBoardStats.Response.newBuilder()
 *             .setCards(cards.size)
 *             .setActiveUsers(users.sumOf { it.count })
 *             .build()
 *     }
 * }
 * ```
 * In Java:
 * ```
 * final class ReadBoardStatsHandler
 *         extends AppQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> {
 *
 *     @Override
 *     public ReadBoardStats.Response execute(ReadBoardStats.Query query,
 *                                            AppQueryContext context) {
 *         var cards = context.run(Card.query().build());
 *         var users = context.run(ActiveUsers.query().build());
 *         return ReadBoardStats.Response.newBuilder()
 *                 .setCards(cards.size())
 *                 .setActiveUsers(users.stream().mapToLong(ActiveUsers::getCount).sum())
 *                 .build();
 *     }
 * }
 * ```
 *
 * ## Where a handler is added
 *
 * A handler is [added][io.spine.server.Application.Builder.add] to the builder of
 * an application, and not to a Bounded Context, because its reads may go to several
 * contexts. An application has one handler for a `Query` type.
 *
 * The [QueryService][io.spine.server.QueryService] of the application passes the queries
 * of clients to the handler. The `Query` message that the handler gets is valid:
 * the service refuses a message that breaks the constraints of its type.
 *
 * ## Reads of a handler
 *
 * A handler reads entity states with [AppQueryContext.run]. Such a read passes the checks
 * of a query that a client sends, and the read-side filters of the Bounded Context that
 * serves it. So a handler gets what the actor of the Application Query may see.
 *
 * ## The response
 *
 * The response passes the [read-side filters][io.spine.server.stand.ReadSideFilter] of
 * the application before the client gets it. If a filter removes the response, the client
 * gets an answer with no `Response` message.
 *
 * ## Threads and failures
 *
 * A handler is called on the thread that serves the request, so it should return quickly.
 * Several threads may call it at the same time. So a handler keeps nothing about a query
 * in its fields.
 *
 * If a handler throws an [Exception], the client gets `INTERNAL_ERROR`, and the failure
 * is written to the [log][io.spine.server.Application.log] of the application. A refused
 * read throws [RefusedReadException]. If the handler does not catch it, the client gets
 * the error case of the refusal.
 *
 * @param Q The type of the `Query` messages that the handler executes.
 * @param R The type of the `Response` messages that the handler returns.
 */
public abstract class AppQueryHandler<Q : AppQueryMessage<R>, R : Message> {

    /**
     * The type of the `Query` messages that this handler executes.
     */
    internal val queryType: TypeName = queryTypeOf(javaClass)

    /**
     * Executes the given query.
     *
     * @param query The `Query` message of the Application Query.
     * @param context Tells who runs the query, and reads entity states for the handler.
     * @return The response to the query.
     * @throws RefusedReadException If a read is refused, and the handler does not handle
     *   the refusal.
     */
    public abstract fun execute(query: Q, context: AppQueryContext): R

    /**
     * Executes the given query, which must be a message of the type [Q].
     */
    internal fun executeUnchecked(query: Message, context: AppQueryContext): R {
        @Suppress("UNCHECKED_CAST") // The service finds the handler by the type of the query.
        return execute(query as Q, context)
    }

    /**
     * The generic parameters of [AppQueryHandler].
     */
    private enum class GenericParameter(
        private val indexValue: Int
    ) : GenericTypeIndex<AppQueryHandler<*, *>> {

        /** The index of the generic type `<Q>`. */
        QUERY(0);

        override fun index(): Int = indexValue
    }

    private companion object {

        /**
         * Obtains the type of the `Query` messages that a handler of the given class executes.
         *
         * @throws IllegalStateException If the class of the handler does not name a generated
         *   class of `Query` messages as its first type argument.
         */
        @Suppress("TooGenericExceptionCaught") // Whatever stops reading the type is rethrown.
        private fun queryTypeOf(handlerClass: Class<out AppQueryHandler<*, *>>): TypeName {
            val argument = GenericParameter.QUERY.argumentIn(handlerClass)
            @Suppress("UNCHECKED_CAST") // The bound of `<Q>` makes the argument a message class.
            val queryClass = argument as Class<out Message>
            try {
                return TypeName.of(queryClass)
            } catch (e: RuntimeException) {
                throw IllegalStateException(
                    "The handler `${handlerClass.sourceName()}` must name the generated class of" +
                            " the `Query` messages that it executes as its first type" +
                            " argument. Got: `${argument.sourceName()}`.",
                    e
                )
            }
        }
    }
}
