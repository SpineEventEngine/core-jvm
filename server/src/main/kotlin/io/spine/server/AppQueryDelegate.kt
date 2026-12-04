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

import com.google.common.collect.ImmutableList
import com.google.protobuf.Message
import io.grpc.BindableService
import io.grpc.stub.StreamObserver
import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.client.AppQuery
import io.spine.client.AppQueryResponse
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.TenantId
import io.spine.logging.Level.Companion.ERROR
import io.spine.server.AppQueryOutcome.Answered
import io.spine.server.AppQueryOutcome.Failed
import io.spine.server.AppQueryOutcome.NotHandled
import io.spine.server.AppQueryOutcome.Refused
import io.spine.server.app.RefusedRequest
import io.spine.type.TypeUrl

/**
 * Serves the Application Queries that the [QueryService] of an application gets.
 *
 * The handler of an Application Query is added to the application, and not to a Bounded
 * Context. So this delegate has no types served by contexts, and each query goes the way of
 * a request that no single context serves:
 *
 *  1. The type of the `Query` message must be known to the server, and must not be internal.
 *  2. The tenant of the query, if any, must be registered in the application.
 *  3. The [AppQueryExecutor] validates the query, finds its handler, and runs it.
 *
 * A problem with a query is written to the [log][Application.log] of the application.
 *
 * @param service The service that gets the queries.
 * @param application The application whose handlers execute the queries.
 * @param reads The delegate that serves the queries to entity states, for the reads
 *   of the handlers.
 */
internal class AppQueryDelegate(
    service: BindableService,
    private val application: Application,
    reads: ServiceDelegate<Query, QueryResponse>
) : ServiceDelegate<AppQuery, AppQueryResponse>(
    service,
    TypeDictionary.newBuilder().build(),
    application
) {

    private val executor = AppQueryExecutor(application, reads)

    override fun enclosedMessageTypes(request: AppQuery): ImmutableList<TypeUrl> =
        ImmutableList.of(TypeUrl.parse(request.message.typeUrl))

    override fun tenantOf(request: AppQuery): TenantId = request.context.tenantId

    override fun refusedRequest(request: AppQuery): RefusedRequest =
        RefusedRequest.newBuilder()
            .setAppQuery(request)
            .build()

    override fun idOf(request: AppQuery): Message = request.id

    /**
     * Returns `null`: no Bounded Context serves an Application Query, so no context records
     * a query that has no tenant. Each read of the handler has its tenant checked instead.
     */
    override fun tenantNotSpecified(request: AppQuery): EventMessage? = null

    /**
     * Returns `null`, for the reason that [tenantNotSpecified] gives.
     */
    override fun tenantNotExpected(request: AppQuery, tenant: TenantId): EventMessage? = null

    /**
     * Never called, as [serve] for a Bounded Context is not: the failures of the execution
     * are written to the log of the application in [serveNoContext].
     */
    override fun failureEvent(request: AppQuery, error: Error): EventMessage =
        request.executionFailed(error, "The query failed in a Bounded Context.")

    /**
     * Never called: this delegate has no types served by Bounded Contexts.
     */
    override fun serve(
        context: BoundedContext,
        request: AppQuery,
        observer: StreamObserver<AppQueryResponse>,
        params: Any?
    ) {
        error("An Application Query is served by its handler, and not by a Bounded Context.")
    }

    /**
     * Checks the tenant of the query, executes the query, and answers the client.
     */
    override fun serveNoContext(
        request: AppQuery,
        observer: StreamObserver<AppQueryResponse>,
        params: Any?
    ) {
        if (!admittedToAll(request, observer)) {
            return
        }
        when (val outcome = executor.execute(request)) {
            is Answered -> {
                observer.onNext(outcome.response)
                observer.onCompleted()
            }
            is Refused -> refuse(request, outcome.errorCase, observer, outcome.reason)
            is NotHandled -> refuseUnsupported(request, observer, outcome.reason)
            is Failed -> {
                application.log().logEvent(ERROR) { outcome.event }
                respondWithError(request, INTERNAL_ERROR, observer)
            }
        }
    }
}
