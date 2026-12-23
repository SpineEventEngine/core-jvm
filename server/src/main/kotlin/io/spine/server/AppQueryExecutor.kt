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

package io.spine.server

import com.google.protobuf.Message
import io.spine.base.EntityState
import io.spine.base.Error
import io.spine.base.Errors
import io.spine.client.ActorRequestFactory
import io.spine.client.AppQuery
import io.spine.client.AppQueryResponse
import io.spine.client.EntityQueryToProto
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.core.ActorContext
import io.spine.core.ErrorCase
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.Responses
import io.spine.grpc.MemoizingObserver
import io.spine.grpc.StreamObservers.errorCaseOf
import io.spine.protobuf.AnyPacker
import io.spine.query.EntityQuery
import io.spine.server.AppQueryOutcome.Answered
import io.spine.server.AppQueryOutcome.Failed
import io.spine.server.AppQueryOutcome.NotHandled
import io.spine.server.AppQueryOutcome.Refused
import io.spine.server.app.AppQueryExecutionFailed
import io.spine.server.app.appQueryExecutionFailed
import io.spine.server.query.AppQueryContext
import io.spine.server.query.AppQueryHandler
import io.spine.server.query.RefusedReadException
import io.spine.server.stand.ReadSideOperation
import io.spine.type.TypeName
import io.spine.type.sourceName
import io.spine.validation.Validate
import io.spine.validation.ViolationText

/**
 * Tells how the execution of an Application Query ended.
 */
internal sealed interface AppQueryOutcome {

    /**
     * The handler executed the query.
     *
     * @property response The answer for the client.
     */
    class Answered(val response: AppQueryResponse) : AppQueryOutcome

    /**
     * The query is refused.
     *
     * @property errorCase The kind of the problem, which the client gets.
     * @property reason Why the query is refused, for the log of the application.
     */
    class Refused(val errorCase: ErrorCase, val reason: String) : AppQueryOutcome

    /**
     * The application has no handler for the query.
     *
     * @property reason Why the query is refused, for the log of the application.
     */
    class NotHandled(val reason: String) : AppQueryOutcome

    /**
     * The handler of the query, or a read-side filter of its response, failed.
     *
     * @property event The record of the failure, for the log of the application.
     */
    class Failed(val event: AppQueryExecutionFailed) : AppQueryOutcome
}

/**
 * Executes Application Queries with the handlers of an application.
 *
 * @param application The application whose handlers execute the queries.
 * @param reads The delegate of the `QueryService` that serves the queries to entity states.
 *   The reads of the handlers go through it, so they pass the checks of a query that
 *   a client sends.
 */
internal class AppQueryExecutor(
    private val application: Application,
    private val reads: ServiceDelegate<Query, QueryResponse>
) {

    /**
     * Executes the given query, whose `Query` message has a type known to the server.
     *
     * The query is refused if it breaks the constraints of [AppQuery], or if
     * the application has no handler for it.
     */
    fun execute(request: AppQuery): AppQueryOutcome {
        val violations = Validate.violationsOf(request)
        if (violations.isNotEmpty()) {
            return Refused(INVALID_REQUEST, ViolationText.ofAll(violations))
        }
        val type = TypeName.ofEnclosed(request.message)
        val handler = application.appQueryHandlers.find(type)
        return if (handler == null) {
            NotHandled(
                "The application has no handler for the Application Queries of" +
                        " the type `$type`."
            )
        } else {
            execute(request, handler)
        }
    }

    /**
     * Unpacks the `Query` message of the given request, and passes it to the handler.
     *
     * The query is refused if the message cannot be unpacked, or breaks the constraints
     * of its type.
     */
    @Suppress("TooGenericExceptionCaught") // Whatever stops unpacking refuses the query.
    private fun execute(request: AppQuery, handler: AppQueryHandler<*, *>): AppQueryOutcome {
        val query = try {
            AnyPacker.unpack(request.message)
        } catch (e: RuntimeException) {
            return Refused(
                INVALID_REQUEST,
                "The message of the Application Query cannot be unpacked: ${e.message}"
            )
        }
        val violations = Validate.violationsOf(query)
        return if (violations.isEmpty()) {
            run(handler = handler, query = query, request = request)
        } else {
            Refused(INVALID_REQUEST, ViolationText.ofAll(violations))
        }
    }

    /**
     * Runs the handler, and prepares the answer with its response.
     *
     * If a read of the handler is refused, and the handler does not catch the exception,
     * the whole query is refused with the error case of the read.
     *
     * Any other exception of the handler fails the query, also a checked one: a handler
     * written in Kotlin may throw it without declaring it. A handler written in Java may
     * return `null`, which fails the query too.
     */
    @Suppress("TooGenericExceptionCaught") // A handler is the code of the application.
    private fun run(
        handler: AppQueryHandler<*, *>,
        query: Message,
        request: AppQuery
    ): AppQueryOutcome =
        try {
            val response: Message? = handler.executeUnchecked(query, HandlerReads(request, reads))
            checkNotNull(response) { "The handler returned `null` instead of a response." }
            answerWith(response, request)
        } catch (e: RefusedReadException) {
            Refused(
                e.errorCase,
                "${e.message} The handler `${handler.javaClass.sourceName()}` made the read for" +
                        " the Application Query with the ID `${request.id.value}`."
            )
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            handlerFailed(handler, request, e)
        } catch (e: Exception) {
            handlerFailed(handler, request, e)
        }

    /**
     * Creates the outcome telling that the given handler failed with the given exception.
     */
    private fun handlerFailed(
        handler: AppQueryHandler<*, *>,
        request: AppQuery,
        cause: Exception
    ): Failed =
        Failed(
            request.executionFailed(
                cause, "The handler `${handler.javaClass.sourceName()}` failed."
            )
        )

    /**
     * Passes the response of a handler through the read-side filters of the application,
     * and packs what the filters leave into the answer.
     *
     * The answer has no message if a filter removes the response.
     *
     * The filters report any exception of a filter as an `IllegalStateException`, also
     * a checked one, and keep the thread interrupted if the filter was interrupted. So
     * catching `RuntimeException` here is enough to tell a failure of a filter from
     * a failure of the handler.
     */
    @Suppress("TooGenericExceptionCaught") // A filter is the code of the application.
    private fun answerWith(response: Message, request: AppQuery): AppQueryOutcome =
        try {
            val operation = ReadSideOperation.AppQueryExecution(request)
            val filtered = application.readSideFilters
                .applyTo(message = response, operation = operation, eventContext = null)
            val answer = AppQueryResponse.newBuilder()
                .setResponse(Responses.ok())
            if (filtered != null) {
                answer.addMessage(AnyPacker.pack(filtered))
            }
            Answered(answer.build())
        } catch (e: RuntimeException) {
            Failed(request.executionFailed(
                e, "The response of the handler did not pass the read-side filters" +
                        " of the application."
            ))
        }
}

/**
 * Creates the record of the failure to execute this Application Query.
 *
 * @param cause The exception that stopped the query.
 * @param reason Why the query failed, for a person or an agent reading the log.
 */
internal fun AppQuery.executionFailed(
    cause: Exception,
    reason: String
): AppQueryExecutionFailed = executionFailed(Errors.fromThrowable(cause), reason)

/**
 * Creates the record of the failure to execute this Application Query.
 *
 * @param error The error that stopped the query.
 * @param reason Why the query failed, for a person or an agent reading the log.
 */
internal fun AppQuery.executionFailed(error: Error, reason: String): AppQueryExecutionFailed {
    val request = this
    return appQueryExecutionFailed {
        query = request
        this.error = error
        this.reason = reason
    }
}

/**
 * Reads entity states for the handler of the given Application Query.
 *
 * Each read is a query to entity states made on behalf of the actor of the Application
 * Query. The [reads] delegate serves it as it serves a query of a client.
 *
 * The delegate is told which Application Query the read belongs to. So it skips
 * the read-side filters of the application, which are applied to the response of
 * the handler.
 */
private class HandlerReads(
    private val appQuery: AppQuery,
    private val reads: ServiceDelegate<Query, QueryResponse>
) : AppQueryContext {

    private val toProto = EntityQueryToProto.transformWith(
        ActorRequestFactory.fromContext(appQuery.context).query()
    )

    override val actorContext: ActorContext
        get() = appQuery.context

    override fun <S : EntityState<*>> run(query: EntityQuery<*, S, *>): List<S> {
        val read = toProto.apply(query)
        // The read is synchronous: the observer has the result when the call returns.
        val observer = MemoizingObserver<QueryResponse>()
        reads.serve(read, observer, appQuery)
        val error = observer.error
        if (error != null) {
            val errorCase = errorCaseOf(error).orElse(INTERNAL_ERROR)
            throw RefusedReadException(errorCase, read.targetType())
        }
        val stateClass = query.subject().recordType()
        return observer.firstResponse()
            .messageList
            .map { AnyPacker.unpack(it.state, stateClass) }
    }
}
