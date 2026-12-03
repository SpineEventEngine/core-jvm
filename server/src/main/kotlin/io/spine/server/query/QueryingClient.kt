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
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.client.actorRequestFactory
import io.spine.core.userId
import io.spine.protobuf.AnyPacker
import io.spine.server.BoundedContext
import io.spine.collect.theOnly
import java.util.*

/**
 * A builder for queries to the states of entities.
 *
 * @param T the type of entity states to query.
 */
public class QueryingClient<T : EntityState<*>>(
    private val context: BoundedContext,
    private val type: Class<T>,
    actorName: String
) {

    private val actor = userId { value = actorName }
    private val factory = actorRequestFactory(actor)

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
        val queries = factory.query()
        return if (id == null) {
            queries.all(type)
        } else {
            queries.byIds(type, setOf(id))
        }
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
