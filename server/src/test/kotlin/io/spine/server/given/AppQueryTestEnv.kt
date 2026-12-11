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

package io.spine.server.given

import com.google.protobuf.Message
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.base.AppQueryMessage
import io.spine.base.CommandMessage
import io.spine.base.Identifier.newUuid
import io.spine.client.AppQuery
import io.spine.client.AppQueryResponse
import io.spine.core.Ack
import io.spine.core.TenantId
import io.spine.core.userId
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.protobuf.AnyPacker
import io.spine.server.Application
import io.spine.server.BoundedContext
import io.spine.server.QueryService
import io.spine.server.query.AppQueryContext
import io.spine.server.query.AppQueryHandler
import io.spine.server.stand.ReadSideFilter
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.board.Card
import io.spine.test.client.board.CardStatus
import io.spine.test.client.board.CardStatus.OPEN
import io.spine.test.client.board.cardId
import io.spine.test.client.board.command.completeCard
import io.spine.test.client.board.command.createCard
import io.spine.test.client.users.command.logInUser
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.RecordingLog
import io.spine.testing.server.testApplication
import io.spine.test.client.board.NAME as BOARD
import io.spine.test.client.board.builder as boardBuilder
import io.spine.test.client.users.NAME as USERS
import io.spine.test.client.users.builder as usersBuilder

/**
 * Creates a handler of the Application Queries with the `Query` messages of the type [Q]
 * that does what the given function does.
 *
 * The handler is an anonymous class of the call site, so it names [Q] and [R] as its
 * type arguments.
 */
internal inline fun <reified Q : AppQueryMessage<R>, reified R : Message> appQueryHandler(
    crossinline body: (query: Q, context: AppQueryContext) -> R
): AppQueryHandler<Q, R> = object : AppQueryHandler<Q, R>() {
    override fun execute(query: Q, context: AppQueryContext): R = body(query, context)
}

/**
 * Creates the `Query` message that asks for the cards with the given status.
 */
internal fun cardsWith(status: CardStatus = OPEN): ReadBoardStats.Query =
    ReadBoardStats.Query.newBuilder()
        .setStatus(status)
        .build()

/**
 * Obtains the only message of this answer, which must be of the type [R].
 */
internal inline fun <reified R : Message> AppQueryResponse.only(): R =
    AnyPacker.unpack(messageList.single(), R::class.java)

/**
 * An application of the Board and the Users contexts, with the `QueryService` that executes
 * its Application Queries.
 *
 * The application writes its log to the [log], and each of the two contexts has a monitor
 * of the problems that its System context records.
 *
 * @param multiTenant Tells if both contexts are multi-tenant.
 * @param tenant The tenant of the requests that the fixture creates, or `null` if
 *   the requests have no tenant. The tenant is registered in the application.
 * @param ofBoard The read-side filters of the Board context.
 * @param configure Adds the handlers of Application Queries, the read-side filters, and
 *   more contexts to the application.
 */
internal class BoardServer(
    multiTenant: Boolean = false,
    tenant: TenantId? = null,
    ofBoard: List<ReadSideFilter<*>> = listOf(),
    configure: Application.Builder.() -> Unit = {}
) : AutoCloseable {

    /**
     * The log of the application.
     */
    val log = RecordingLog()

    /**
     * The problems with requests that the Board context recorded.
     */
    val boardProblems = RequestEventMonitor()

    /**
     * The problems with requests that the Users context recorded.
     */
    val usersProblems = RequestEventMonitor()

    /**
     * The application of the two contexts.
     */
    val application: Application = testApplication {
        applicationLog = log
        val board = boardBuilder(multiTenant).addEventDispatcher(boardProblems)
        ofBoard.forEach { board.addReadSideFilter(it) }
        add(board)
        add(usersBuilder(multiTenant).addEventDispatcher(usersProblems))
        configure()
    }

    /**
     * The factory of the requests of the fixture.
     */
    val requests: TestActorRequestFactory = requestsOf(tenant)

    private val service = QueryService.of(application)

    /**
     * Creates the factory of requests made on behalf of the given tenant, which is
     * registered in the application.
     *
     * @param tenant The tenant, or `null` for the requests without a tenant.
     */
    fun requestsOf(tenant: TenantId?): TestActorRequestFactory {
        if (tenant == null) {
            return TestActorRequestFactory(javaClass)
        }
        application.tenantIndex().keep(tenant)
        return TestActorRequestFactory(javaClass, tenant)
    }

    /**
     * Creates the request to execute the Application Query with the given message.
     */
    fun appQuery(
        message: AppQueryMessage<*> = cardsWith(OPEN),
        by: TestActorRequestFactory = requests
    ): AppQuery = by.query().appQuery(message)

    /**
     * Puts a card with the given title on the board.
     *
     * @param title The title of the card.
     * @param done Tells if the work on the card is done. The card is open otherwise.
     * @param by The factory of the commands, which tells their tenant.
     */
    fun createCard(
        title: String,
        done: Boolean = false,
        by: TestActorRequestFactory = requests
    ) {
        val card = cardId { uuid = newUuid() }
        post(BOARD, by, createCard {
            id = card
            this.title = title
        })
        if (done) {
            post(BOARD, by, completeCard { id = card })
        }
    }

    /**
     * Makes the given number of users active.
     */
    fun logIn(users: Int, by: TestActorRequestFactory = requests) {
        repeat(users) {
            post(USERS, by, logInUser { user = userId { value = newUuid() } })
        }
    }

    /**
     * Executes the given Application Query, expecting the call to succeed.
     *
     * @return The answer of the service.
     */
    fun execute(query: AppQuery): AppQueryResponse {
        val observer = memoizingObserver<AppQueryResponse>()
        service.execute(query, observer)
        observer.error.shouldBeNull()
        observer.isCompleted.shouldBeTrue()
        return observer.responses().single()
    }

    /**
     * Executes the given Application Query, expecting the call to fail.
     *
     * @return The error of the call.
     */
    fun failToExecute(query: AppQuery): Throwable {
        val observer = memoizingObserver<AppQueryResponse>()
        service.execute(query, observer)
        observer.responses().shouldBeEmpty()
        return observer.error.shouldNotBeNull()
    }

    /**
     * Reads the cards with the given status through the Application Query, expecting
     * the call to succeed.
     */
    fun readStats(
        status: CardStatus = OPEN,
        by: TestActorRequestFactory = requests
    ): ReadBoardStats.Response = execute(appQuery(cardsWith(status), by)).only()

    override fun close() {
        application.close()
    }

    private fun post(context: String, by: TestActorRequestFactory, message: CommandMessage) {
        val observer = memoizingObserver<Ack>()
        context(context).commandBus().post(by.createCommand(message), observer)
        observer.firstResponse().status.hasOk() shouldBe true
    }

    private fun context(name: String): BoundedContext =
        application.contexts().single { it.name().value == name }
}

/**
 * Obtains the titles of the given cards, in the order of the cards.
 */
internal fun List<Card>.titles(): List<String> = map { it.title }
