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
import io.spine.client.grpc.QueryServiceGrpc
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.TenantId
import io.spine.logging.WithLogging
import io.spine.server.app.RefusedRequest
import io.spine.server.stand.InvalidRequestException
import io.spine.server.stand.ReadSideFilters
import io.spine.server.stand.UnsupportedRequestException
import io.spine.system.server.event.QueryExecutionFailed
import io.spine.system.server.event.QueryTenantNotExpected
import io.spine.system.server.event.QueryTenantNotSpecified
import io.spine.system.server.event.QueryValidationFailed
import io.spine.system.server.event.UnsupportedQueryReceived
import io.spine.type.TypeUrl
import io.spine.type.shortDebugString

/**
 * The `QueryService` provides a synchronous way to fetch read-side state from the server.
 *
 * The service serves the queries with the Bounded Contexts of an [Application].
 * A query to a multi-tenant context must have a tenant registered in
 * the [tenant index][Application.tenantIndex] of the application, and a query to
 * a single-tenant context must have no tenant.
 *
 * The entity states of a response pass the
 * [read-side filters][io.spine.server.stand.ReadSideFilter] of the Bounded Context
 * that serves the query, and then the filters of the application.
 *
 * The service also [executes][execute] Application Queries: the reads that an application
 * declares itself, each with a `Query` and a `Response` message. The application executes
 * such a query with the [handler][io.spine.server.query.AppQueryHandler] added to it for
 * the type of the `Query`. The handler may read entity states from several Bounded Contexts.
 * If the Application Query has a tenant, the tenant must be registered in the tenant index
 * of the application.
 *
 * For asynchronous read-side updates please see [SubscriptionService].
 */
public class QueryService private constructor(
    types: TypeDictionary,
    application: Application
) : QueryServiceGrpc.QueryServiceImplBase(), WithLogging {

    private val impl = QueryServiceImpl(this, types, application)
    private val appQueries = AppQueryDelegate(this, application, impl)

    /**
     * Executes the passed query returning results to the passed observer.
     *
     * A query that cannot be served fails the call with a status that carries only
     * the [kind][io.spine.core.ErrorCase] of the problem, which the client obtains with
     * [StreamObservers.errorCaseOf(Throwable)][io.spine.grpc.StreamObservers.errorCaseOf].
     * The details of the problem stay on the server side. A `null` query, which only
     * a Java caller can pass, is refused as an invalid request.
     */
    override fun read(query: Query?, observer: StreamObserver<QueryResponse>) {
        logger.atDebug().log { "Incoming query: `${query?.shortDebugString()}`." }
        impl.serve(query, observer, null)
    }

    /**
     * Executes the passed Application Query with its handler, returning the response to
     * the passed observer.
     *
     * The answer has the `Response` message of the Application Query, or no message
     * if a read-side filter of the application removed it.
     *
     * A query that cannot be executed fails the call with a status that carries only
     * the [kind][io.spine.core.ErrorCase] of the problem, as [read] does. A `null` query,
     * which only a Java caller can pass, is refused as an invalid request.
     */
    override fun execute(query: AppQuery?, observer: StreamObserver<AppQueryResponse>) {
        logger.atDebug().log { "Incoming Application Query: `${query?.shortDebugString()}`." }
        appQueries.serve(query, observer, null)
    }

    private class QueryServiceImpl(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : ServiceDelegate<Query, QueryResponse>(service, types, application) {

        override fun enclosedMessageTypes(request: Query): ImmutableList<TypeUrl> =
            ImmutableList.of(request.target.type())

        override fun tenantOf(request: Query): TenantId = request.context.tenantId

        override fun idOf(request: Query): Message = request.id

        override fun refusedRequest(request: Query): RefusedRequest =
            RefusedRequest.newBuilder()
                .setQuery(request)
                .build()

        override fun tenantNotSpecified(request: Query): EventMessage =
            QueryTenantNotSpecified.newBuilder()
                .setId(request.id)
                .setActorContext(request.context)
                .build()

        override fun tenantNotExpected(request: Query, tenant: TenantId): EventMessage =
            QueryTenantNotExpected.newBuilder()
                .setId(request.id)
                .setActorContext(request.context)
                .setTenant(tenant)
                .build()

        override fun serve(
            context: BoundedContext,
            request: Query,
            observer: StreamObserver<QueryResponse>,
            params: Any?
        ) {
            val enclosing = params as? AppQuery
            val outerFilters = if (enclosing == null) {
                readSideFiltersFor(context)
            } else {
                ReadSideFilters.none()
            }
            try {
                context.stand()
                    .execute(request, observer, outerFilters, enclosing)
            } catch (e: InvalidRequestException) {
                val failed = QueryValidationFailed.newBuilder()
                    .setId(request.id)
                    .setValidationError(e.validationError())
                    .setActorContext(request.context)
                    .build()
                reject(context, request, failed, INVALID_REQUEST, observer)
            } catch (ignored: UnsupportedRequestException) {
                val unsupported = UnsupportedQueryReceived.newBuilder()
                    .setId(request.id)
                    .setTypeUrl(request.target.type)
                    .setActorContext(request.context)
                    .build()
                reject(context, request, unsupported, UNSUPPORTED_REQUEST, observer)
            }
        }

        /**
         * Responds with [UNSUPPORTED_REQUEST][io.spine.core.ErrorCase.UNSUPPORTED_REQUEST],
         * since no bounded context exposes the target type of the query.
         */
        override fun serveNoContext(
            request: Query,
            observer: StreamObserver<QueryResponse>,
            params: Any?
        ) {
            refuseNotServed(request, observer)
        }

        override fun failureEvent(request: Query, error: Error): EventMessage =
            QueryExecutionFailed.newBuilder()
                .setId(request.id)
                .setError(error)
                .setActorContext(request.context)
                .build()
    }

    public companion object {

        /**
         * Creates the service that serves the queries with the Bounded Contexts
         * of the given application.
         */
        @JvmStatic
        public fun of(application: Application): QueryService {
            val dictionary = TypeDictionary.newBuilder()
            application.contexts().forEach { context ->
                dictionary.putAll(context) { it.stand().exposedTypes() }
            }
            return QueryService(dictionary.build(), application)
        }
    }
}
