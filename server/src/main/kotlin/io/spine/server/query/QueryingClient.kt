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

import io.grpc.stub.StreamObserver
import io.spine.base.EntityState
import io.spine.base.Identifier
import io.spine.client.ActorRequestFactory
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.client.actorRequestFactory
import io.spine.collect.theOnly
import io.spine.core.ActorContext
import io.spine.core.TenantId
import io.spine.core.userId
import io.spine.protobuf.AnyPacker
import io.spine.protobuf.isNotDefault
import io.spine.server.BoundedContext
import io.spine.server.tenant.TenantFunction
import java.util.*

/**
 * A builder for queries to the states of entities.
 *
 * The queries read from inside the given Bounded Context, so they also get the states
 * that the context does not serve to its clients. The states pass
 * the [read-side filters][io.spine.server.stand.ReadSideFilter] of the context, which
 * get the actor of the query as the reader.
 *
 * @param T the type of entity states to query.
 */
public class QueryingClient<T : EntityState<*>> private constructor(
    private val context: BoundedContext,
    private val type: Class<T>,
    private val factory: ActorRequestFactory
) {

    /**
     * Creates a client that reads on behalf of the actor with the given name.
     *
     * In a multi-tenant context, each query of the client reads the entity states of
     * the current tenant. It is the tenant for which the calling code runs, for example,
     * the tenant of the signal that the code handles. If there is no current tenant,
     * the query fails with `IllegalStateException`.
     *
     * @param context The Bounded Context to read from.
     * @param type The class of the entity states to query.
     * @param actorName The name of the actor of the queries.
     */
    public constructor(context: BoundedContext, type: Class<T>, actorName: String) :
            this(context, type, actorRequestFactory(userId { value = actorName }))

    /**
     * Creates a client that reads on behalf of the given actor: the queries get the actor,
     * the tenant, and the time zone of the given actor context.
     *
     * @param context The Bounded Context to read from.
     * @param type The class of the entity states to query.
     * @param actor The actor context of the signal on behalf of which the client reads.
     */
    internal constructor(context: BoundedContext, type: Class<T>, actor: ActorContext) :
            this(context, type, ActorRequestFactory.fromContext(actor))

    /**
     * Obtains a state of an entity by its ID.
     *
     * The value of the ID must be one of the [supported types][io.spine.base.Identifier].
     *
     * @return the state of the entity or `null`, if the entity with the given ID was not found.
     * @throws IllegalArgumentException
     *          if the given ID is not of one of the supported types.
     */
    public fun findById(id: Any): T? {
        Identifier.checkSupported(id.javaClass)
        val query = buildQuery(id)
        val results = execute(query)
        return if (results.isNotEmpty()) {
            results.theOnly()
        } else {
            null
        }
    }

    /**
     * Obtains a state of an entity by its ID.
     *
     * The value of the ID must be one of the [supported types][io.spine.base.Identifier].
     *
     * @return the state of the entity or empty `Optional` if the entity with the given ID
     *         was not found.
     * @throws IllegalArgumentException
     *          if the given ID is not of one of the supported types.
     * @see [findById]
     */
    @Deprecated(message = "Use `findById(id)` instead.", replaceWith = ReplaceWith("findById(id)"))
    public fun find(id: Any): Optional<T> = Optional.ofNullable(findById(id))

    /**
     * Obtains a state of an entity by its ID.
     *
     * The value of the ID must be one of the [supported types][io.spine.base.Identifier].
     *
     * Does the same as [find] and is provided for fluent calls when called after [Querying.select].
     *
     * @return the state of the entity or empty `Optional` if the entity with the given ID
     *         was not found.
     * @throws IllegalArgumentException
     *          if the given ID is not of one of the supported types.
     * @see [findById]
     */
    @Deprecated(message = "Use `findById()` instead.", replaceWith = ReplaceWith("findById(id)"))
    public fun withId(id: Any): Optional<T> = Optional.ofNullable(findById(id))

    /**
     * Selects all entities of the given type.
     */
    public fun all(): Set<T> {
        val query = buildQuery()
        return execute(query)
    }

    private fun buildQuery(id: Any? = null): Query {
        val queries = requests().query()
        return if (id == null) {
            queries.all(type)
        } else {
            queries.byIds(type, setOf(id))
        }
    }

    /**
     * Obtains the factory that creates the queries of this client.
     *
     * A query to a multi-tenant context must name a tenant. A query without a tenant reads
     * the records of the single-tenant mode, and finds nothing. So if the actor of this
     * client has no tenant, the queries to a multi-tenant context get the current tenant.
     *
     * @throws IllegalStateException If the context is multi-tenant, the actor of this client
     *   has no tenant, and there is no current tenant.
     */
    private fun requests(): ActorRequestFactory {
        val tenantNamed = factory.tenantId()?.isNotDefault() ?: false
        if (tenantNamed || !context.isMultiTenant) {
            return factory
        }
        return ActorRequestFactory.newBuilder()
            .setActor(factory.actor())
            .setZoneId(factory.zoneId())
            .setTenantId(currentTenant())
            .build()
    }

    /**
     * Obtains the tenant for which the calling code runs in the multi-tenant [context].
     *
     * @throws IllegalStateException If there is no current tenant.
     */
    private fun currentTenant(): TenantId {
        val function = object : TenantFunction<TenantId>(/* multiTenant = */ true) {
            override fun apply(tenant: TenantId): TenantId = tenant
        }
        return checkNotNull(function.execute())
    }

    /**
     * Executes the given [query] upon the given [context].
     */
    private fun execute(query: Query): Set<T> {
        val observer = Observer(type)
        context.stand().executeFromInside(query, observer)
        return observer.foundResult().toSet()
    }
}

/**
 * A [StreamObserver] that listens to a single [QueryResponse].
 *
 * The observer persists the [found result][foundResult] as a list of messages.
 */
private class Observer<T : EntityState<*>>(
    private val type: Class<T>
) : StreamObserver<QueryResponse> {

    private var result: List<T>? = null

    override fun onNext(response: QueryResponse) {
        result = response.messageList.map {
            AnyPacker.unpack(it.state, type)
        }
    }

    override fun onError(e: Throwable) {
        throw e
    }

    override fun onCompleted() {
        // Do nothing.
    }

    /**
     * Obtains the found result or throws an `IllegalStateException` if
     * the result has not been received.
     */
    fun foundResult(): List<T> {
        return result ?: error("Query has not yielded any result yet.")
    }
}
