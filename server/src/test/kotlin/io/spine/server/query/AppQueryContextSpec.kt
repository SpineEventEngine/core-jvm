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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.tenantId
import io.spine.server.Application
import io.spine.server.BoundedContext
import io.spine.server.app.UnsupportedRequestRejected
import io.spine.server.bc.given.SecretProjectRepository
import io.spine.server.given.BoardServer
import io.spine.server.given.appQueryHandler
import io.spine.server.given.errorCase
import io.spine.server.given.only
import io.spine.server.given.single
import io.spine.server.given.titles
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideOperation
import io.spine.server.stand.given.readSideFilter
import io.spine.system.server.event.QueryExecutionFailed
import io.spine.system.server.event.QueryTenantNotExpected
import io.spine.system.server.event.QueryTenantNotSpecified
import io.spine.test.bc.SecretProject
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.board.Card
import io.spine.test.client.board.CardStatus.DONE
import io.spine.test.client.tasks.CTask
import io.spine.testing.logging.mute.MuteLogging
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests the reads that the handler of an Application Query makes with its context.
 *
 * The handlers of this suite execute `CountActiveUsers`. They read what a test tells them,
 * and answer with the number that the test gives.
 */
@MuteLogging
@DisplayName("`AppQueryContext` should")
internal class AppQueryContextSpec {

    private var server: BoardServer? = null

    @AfterEach
    fun closeServer() {
        server?.close()
    }

    @Test
    fun `read the entity states that match the query`() {
        var cards = listOf<Card>()
        val board = serve {
            add(reading { context ->
                val done = Card.query()
                    .status().`is`(DONE)
                    .build()
                cards = context.run(done)
            })
        }
        board.createCard("Open")
        board.createCard("Shipped", done = true)
        board.createCard("Sold", done = true)

        board.count()

        cards.titles() shouldContainExactlyInAnyOrder listOf("Shipped", "Sold")
        cards.forEach { it.status shouldBe DONE }
    }

    @Test
    fun `read nothing if no entity state matches the query`() {
        var cards: List<Card>? = null
        val board = serve {
            add(reading { context -> cards = context.run(Card.query().build()) })
        }

        board.count()

        cards.shouldNotBeNull().shouldBeEmpty()
    }

    @Test
    fun `read on behalf of the actor of the Application Query`() {
        val probe = CardFilterProbe()
        val tenant = tenantId { value = "Tenant of the reader" }
        val board = serve(multiTenant = true, ofBoard = listOf(probe)) {
            add(reading { context -> context.run(Card.query().build()) })
        }
        val requests = board.requestsOf(tenant)
        board.createCard("Card of the tenant", by = requests)
        val request = board.appQuery(CountActiveUsers.Query.getDefaultInstance(), requests)

        board.execute(request)

        val read = probe.contexts.single().operation
            .shouldBeInstanceOf<ReadSideOperation.QueryExecution>()
        val reader = read.query.context
        reader.actor shouldBe request.context.actor
        reader.tenantId shouldBe tenant
        reader.zoneId shouldBe request.context.zoneId
    }

    @Nested inner class
    `throw 'RefusedReadException' with` {

        @Test
        fun `'UNSUPPORTED_REQUEST' for an entity state that is internal`() {
            val refused = RefusedRead { it.run(SecretProject.query().build()) }
            val board = serve {
                add(BoundedContext.singleTenant("Secrets").add(SecretProjectRepository()))
                add(refused)
            }

            board.count()

            refused.exception().errorCase shouldBe UNSUPPORTED_REQUEST
        }

        @Test
        fun `'UNSUPPORTED_REQUEST' for an entity state that no context serves`() {
            val refused = RefusedRead { it.run(CTask.query().build()) }
            val board = serve { add(refused) }

            board.count()

            val exception = refused.exception()
            exception.errorCase shouldBe UNSUPPORTED_REQUEST
            exception.message shouldContain "type `${TypeName.of(CTask::class.java)}` was"
        }

        @Test
        fun `'TENANT_ERROR' for a multi-tenant context, if the Application Query has no tenant`() {
            val refused = RefusedRead { it.run(Card.query().build()) }
            val board = serve(multiTenant = true) { add(refused) }

            board.count()

            refused.exception().errorCase shouldBe TENANT_ERROR
            board.boardProblems.single<QueryTenantNotSpecified>()
        }

        @Test
        fun `'TENANT_ERROR' for a single-tenant context, if the Application Query has a tenant`() {
            val refused = RefusedRead { it.run(Card.query().build()) }
            // The application accepts a query with a tenant because of its multi-tenant
            // context. The Board context, which the handler reads, is single-tenant.
            val board = serve {
                add(BoundedContext.multiTenant("Secrets").add(SecretProjectRepository()))
                add(refused)
            }
            val tenant = tenantId { value = "Tenant of the multi-tenant context" }
            val requests = board.requestsOf(tenant)

            board.execute(board.appQuery(CountActiveUsers.Query.getDefaultInstance(), requests))

            refused.exception().errorCase shouldBe TENANT_ERROR
            board.boardProblems.single<QueryTenantNotExpected>().tenant shouldBe tenant
        }

        @Test
        fun `'INTERNAL_ERROR' if a read-side filter of the context fails`() {
            val failing = readSideFilter<Card> { _, _ -> error("The filter fails on purpose.") }
            val refused = RefusedRead { it.run(Card.query().build()) }
            val board = serve(ofBoard = listOf(failing)) { add(refused) }
            board.createCard("Card that the filter fails on")

            board.count()

            refused.exception().errorCase shouldBe INTERNAL_ERROR
            board.boardProblems.single<QueryExecutionFailed>()
        }
    }

    @Test
    fun `record a refused read as a refused query of a client is recorded`() {
        val refused = RefusedRead { it.run(CTask.query().build()) }
        val board = serve { add(refused) }

        board.count()

        val (_, rejected) = board.log.single<UnsupportedRequestRejected>()
        val read = rejected.request.query
        read.targetType() shouldBe TypeName.of(CTask::class.java)
    }

    @Test
    fun `let the handler answer after a refusal that it handles`() {
        val board = serve {
            add(appQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> { _, context ->
                val tasks = try {
                    context.run(CTask.query().build()).size
                } catch (_: RefusedReadException) {
                    -1
                }
                CountActiveUsers.Response.newBuilder()
                    .setCount(tasks.toLong())
                    .build()
            })
        }

        board.count() shouldBe -1
    }

    @Test
    fun `refuse the Application Query with the error case of a refusal left to it`() {
        val board = serve {
            add(reading { context -> context.run(CTask.query().build()) })
        }
        val request = board.appQuery(CountActiveUsers.Query.getDefaultInstance())

        board.failToExecute(request).errorCase() shouldBe UNSUPPORTED_REQUEST

        val reason = board.log.records.last().message.shouldNotBeNull()
        reason shouldContain "type `${TypeName.of(CTask::class.java)}` was"
        reason shouldContain request.id.value
    }

    /**
     * Creates the application of the Board and the Users contexts, which is closed after
     * the test.
     */
    private fun serve(
        multiTenant: Boolean = false,
        ofBoard: List<ReadSideFilter<*>> = listOf(),
        configure: Application.Builder.() -> Unit
    ): BoardServer {
        val result = BoardServer(multiTenant, ofBoard = ofBoard, configure = configure)
        server = result
        return result
    }
}

/**
 * Executes `CountActiveUsers` with the handler of this server, expecting the call
 * to succeed.
 *
 * @return The number that the handler answered with.
 */
private fun BoardServer.count(): Long =
    execute(appQuery(CountActiveUsers.Query.getDefaultInstance()))
        .only<CountActiveUsers.Response>()
        .count

/**
 * Creates a handler of `CountActiveUsers` that makes the given read, and answers with zero.
 */
private fun reading(
    read: (AppQueryContext) -> Unit
): AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> =
    appQueryHandler { _, context ->
        read(context)
        CountActiveUsers.Response.getDefaultInstance()
    }

/**
 * A handler of `CountActiveUsers` that makes the given read, expects it to be refused,
 * and answers with zero.
 */
private class RefusedRead(
    private val read: (AppQueryContext) -> Unit
) : AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>() {

    private var refusal: RefusedReadException? = null

    /**
     * Obtains the exception of the refused read, asserting that the handler was called.
     */
    fun exception(): RefusedReadException = refusal.shouldNotBeNull()

    override fun execute(
        query: CountActiveUsers.Query,
        context: AppQueryContext
    ): CountActiveUsers.Response {
        refusal = shouldThrow<RefusedReadException> { read(context) }
        return CountActiveUsers.Response.getDefaultInstance()
    }
}

/**
 * A read-side filter that remembers the contexts of its calls, and passes cards as they are.
 */
private class CardFilterProbe : ReadSideFilter<Card>() {

    private val recorded = mutableListOf<ReadSideContext>()

    /**
     * The contexts of the calls, in the order of the calls.
     */
    val contexts: List<ReadSideContext> = recorded

    override fun filter(message: Card, context: ReadSideContext): Card {
        recorded.add(context)
        return message
    }
}
