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
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.TenantId
import io.spine.logging.Level.Companion.ERROR
import io.spine.logging.Level.Companion.WARNING
import io.spine.protobuf.isNotDefault
import io.spine.server.AppQueryOutcome.Answered
import io.spine.server.AppQueryOutcome.Failed
import io.spine.server.AppQueryOutcome.NotHandled
import io.spine.server.AppQueryOutcome.Refused
import io.spine.server.app.RefusedRequest
import io.spine.server.app.RequestOfUnregisteredTenantRejected
import io.spine.server.app.requestOfUnregisteredTenantRejected
import io.spine.server.type.requestedTypeName
import io.spine.type.TypeName

/**
 * Serves the Application Queries that the [QueryService] of an application gets.
 *
 * The handler of an Application Query is added to the application, and not to a Bounded
 * Context. So this delegate has no types served by contexts, and each query goes the way of
 * a request that no single context serves:
 *
 *  1. The type of the `Query` message must be known to the server, and must not be internal.
 *  2. The tenant of the query, if any, must be registered in the application.
 *     An application without multi-tenant contexts has no tenants, so it refuses
 *     a query with a tenant.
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

    /**
     * The name of the service, for the records of the log.
     */
    private val serviceName: String = service.javaClass.simpleName

    override fun enclosedMessageTypes(request: AppQuery): ImmutableList<TypeName> =
        ImmutableList.of(request.message.requestedTypeName())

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
        if (!tenantKnown(request, observer)) {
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

    /**
     * Checks that the tenant of the query, if any, is a tenant of the application.
     *
     * An application without multi-tenant Bounded Contexts has no tenants, so it refuses
     * a query with a tenant. It does so without asking its tenant index: such
     * an application does not create one. In an application with a multi-tenant context,
     * the tenant must be registered.
     *
     * A query without a tenant passes this check, because its handler may need no data
     * of a tenant. Each read of the handler has its tenant checked by the context that
     * serves the read.
     *
     * @return `true` if the query may be executed. Otherwise, the client is answered
     *   with `TENANT_ERROR`, and the refusal is written to the log of the application.
     */
    private fun tenantKnown(
        request: AppQuery,
        observer: StreamObserver<AppQueryResponse>
    ): Boolean {
        val tenant = tenantOf(request)
        val hasTenants = application.contexts().any { it.isMultiTenant }
        if (tenant.isNotDefault() && !hasTenants) {
            application.log().logEvent(WARNING) {
                queryWithTenantRejected(refusedRequest(request), tenant, serviceName)
            }
            respondWithError(request, TENANT_ERROR, observer)
            return false
        }
        return admittedToAll(request, observer)
    }
}

/**
 * Creates the record of an Application Query that has a tenant, and is refused by
 * an application that has no multi-tenant Bounded Contexts.
 *
 * @param request The refused query.
 * @param tenant The tenant of the query.
 * @param service The name of the service that refused the query.
 */
private fun queryWithTenantRejected(
    request: RefusedRequest,
    tenant: TenantId,
    service: String
): RequestOfUnregisteredTenantRejected =
    requestOfUnregisteredTenantRejected {
        this.request = request
        this.tenant = tenant
        reason = "`$service` rejected the Application Query, since it has a tenant, and" +
                " the application has no multi-tenant Bounded Contexts."
    }
