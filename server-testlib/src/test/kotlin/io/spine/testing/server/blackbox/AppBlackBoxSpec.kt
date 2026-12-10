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

package io.spine.testing.server.blackbox

import io.grpc.StatusRuntimeException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.base.EventMessage
import io.spine.base.Identifier.newUuid
import io.spine.core.ActorContext
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.UserId
import io.spine.core.tenantId
import io.spine.core.userId
import io.spine.logging.Level
import io.spine.net.emailAddress
import io.spine.server.Application
import io.spine.server.app.ApplicationLog
import io.spine.server.app.UnsupportedRequestRejected
import io.spine.server.query.AppQueryContext
import io.spine.server.query.AppQueryHandler
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.CountActiveUsersHandler
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.app.ReadBoardStatsHandler
import io.spine.test.client.board.CardStatus
import io.spine.test.client.board.CardStatus.DONE
import io.spine.test.client.board.CardStatus.OPEN
import io.spine.test.client.board.cardId
import io.spine.test.client.board.command.CreateCard
import io.spine.test.client.board.command.completeCard
import io.spine.test.client.board.command.createCard
import io.spine.test.client.board.event.CardCreated
import io.spine.test.client.users.command.logInUser
import io.spine.test.client.users.command.unsupportedCommand
import io.spine.test.client.users.event.userLoggedIn
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.blackbox.given.RepositoryThrowingExceptionOnClose
import io.spine.time.ZoneIds
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import io.spine.test.client.board.NAME as BOARD
import io.spine.test.client.board.builder as boardBuilder
import io.spine.test.client.users.NAME as USERS
import io.spine.test.client.users.builder as usersBuilder

@MuteLogging
@DisplayName("`AppBlackBox` should")
internal class AppBlackBoxSpec {

    private val alice = user("Alice")
    private val bob = user("Bob")

    private var opened: AppBlackBox? = null

    @AfterEach
    fun closeApplication() {
        opened?.close()
    }

    @Nested inner class
    `run an Application Query` {

        @Test
        fun `joining the data of several contexts`() {
            val app = open { add(ReadBoardStatsHandler()) }
            app.receivesCommands(newCard("Draw"), logInUser { user = alice })
            app.context(USERS).receivesEvent(userLoggedIn { user = bob })

            val stats = app.run(cardsWith(OPEN)).shouldNotBeNull()

            stats.cardList.map { it.title } shouldContainExactly listOf("Draw")
            stats.activeUsers shouldBe 2
        }

        @Test
        fun `returning 'null' if a filter of the application removes the response`() {
            val app = open {
                add(CountActiveUsersHandler())
                addReadSideFilter(OnlyFor(alice))
            }

            app.withActor(alice).run(countUsers).shouldNotBeNull()
            app.withActor(bob).run(countUsers).shouldBeNull()
        }

        @Test
        fun `on behalf of the current actor, in the current time zone`() {
            val handler = ActorProbe()
            val app = open { add(handler) }
            val zone = ZoneIds.of("Europe/Lisbon")

            app.withActor(alice)
                .`in`(zone)
                .run(countUsers)
            app.withActor(bob)
                .run(countUsers)

            handler.actors.map { it.actor } shouldContainExactly listOf(alice, bob)
            handler.actors.map { it.zoneId } shouldContainExactly listOf(zone, zone)
        }
    }

    @Nested inner class
    `fail the test that runs an Application Query, telling` {

        @Test
        fun `the reason of a refusal`() {
            val app = open()

            val failure = shouldThrow<AssertionError> { app.run(countUsers) }

            failure.message shouldContain CountActiveUsers.Query.getDescriptor().fullName
            failure.message shouldContain UNSUPPORTED_REQUEST.name
            failure.message shouldContain "no handler"
        }

        @Test
        fun `the reason of refusing an invalid query`() {
            val app = open { add(ReadBoardStatsHandler()) }

            val failure = shouldThrow<AssertionError> {
                app.run(ReadBoardStats.Query.getDefaultInstance())
            }

            failure.message shouldContain "status"
        }

        @Test
        fun `the exception of the handler`() {
            val app = open { add(FailingHandler()) }

            val failure = shouldThrow<AssertionError> { app.run(countUsers) }

            failure.message shouldContain INTERNAL_ERROR.name
            failure.message shouldContain FailingHandler.MESSAGE
        }

        @Test
        fun `nothing about the queries run before`() {
            val app = open { add(FailingHandler()) }
            app.assertAppQuery(countUsers).isRefusedWith(INTERNAL_ERROR)

            val failure = shouldThrow<AssertionError> { app.run(cardsWith(OPEN)) }

            failure.message.shouldNotBeNull()
                .contains(FailingHandler.MESSAGE)
                .shouldBeFalse()
        }
    }

    @Nested inner class
    `provide the subject for` {

        @Test
        fun `a response`() {
            val app = open { add(CountActiveUsersHandler()) }
            app.receivesCommand(logInUser { user = alice })

            app.assertAppQuery(countUsers)
                .hasResponseThat()
                .isEqualTo(CountActiveUsers.Response.newBuilder().setCount(1).build())
        }

        @Test
        fun `a removed response`() {
            val app = open {
                add(CountActiveUsersHandler())
                addReadSideFilter(OnlyFor(alice))
            }

            app.withActor(bob)
                .assertAppQuery(countUsers)
                .hasNoResponse()
        }

        @Test
        fun `a refusal`() {
            open().assertAppQuery(countUsers).isRefusedWith(UNSUPPORTED_REQUEST)
        }
    }

    @Nested inner class
    `pass a command` {

        @Test
        fun `to the context that handles it`() {
            val app = open()

            app.receivesCommand(newCard("Draw"))

            app.context(BOARD).assertEvents().withType(CardCreated::class.java).hasSize(1)
            app.context(USERS).assertEvents().isEmpty()
        }

        @Test
        fun `in the order of the given commands`() {
            val app = open { add(ReadBoardStatsHandler()) }
            val draw = newCard("Draw")

            app.receivesCommands(listOf(draw, completeCard { id = draw.id }))

            app.run(cardsWith(DONE)).shouldNotBeNull().cardList shouldHaveSize 1
            app.run(cardsWith(OPEN)).shouldNotBeNull().cardList.shouldBeEmpty()
        }

        @Test
        fun `keeping it out of the commands that the context produced`() {
            val app = open()

            app.receivesCommand(newCard("Draw"))

            app.context(BOARD).assertCommands().isEmpty()
        }

        @Test
        fun `on behalf of the current actor`() {
            val app = open()

            app.withActor(alice).receivesCommand(newCard("Draw"))

            val created = app.context(BOARD).allEvents().single()
            created.actorContext().actor shouldBe alice
        }

        @Test
        fun `failing the test if no context handles it`() {
            val app = open()

            val failure = shouldThrow<AssertionError> {
                app.receivesCommand(unsupportedCommand { user = alice })
            }

            failure.message shouldContain "UnsupportedCommand"
        }
    }

    @Nested inner class
    `obtain a context by its name` {

        @Test
        fun `returning the same black box each time`() {
            val app = open()

            val board = app.context(BOARD)

            board.name().value shouldBe BOARD
            app.context(BOARD) shouldBeSameInstanceAs board
        }

        @Test
        fun `naming the contexts of the application if there is no such context`() {
            val app = open()

            val failure = shouldThrow<IllegalArgumentException> { app.context("Billing") }

            failure.message shouldContain "Billing"
            failure.message shouldContain BOARD
            failure.message shouldContain USERS
        }
    }

    @Nested inner class
    `in a multi-tenant application` {

        private val ours = tenantId { value = "Our tenant" }
        private val theirs = tenantId { value = "Their tenant" }

        @Test
        fun `work on behalf of the current tenant`() {
            val app = open(multiTenant = true) { add(ReadBoardStatsHandler()) }
            app.withTenant(ours)
                .receivesCommands(newCard("Ours"), logInUser { user = alice })
            app.withTenant(theirs)
                .receivesCommand(newCard("Theirs"))

            val their = app.run(cardsWith(OPEN)).shouldNotBeNull()
            val our = app.withTenant(ours).run(cardsWith(OPEN)).shouldNotBeNull()

            their.cardList.map { it.title } shouldContainExactly listOf("Theirs")
            their.activeUsers shouldBe 0
            our.cardList.map { it.title } shouldContainExactly listOf("Ours")
            our.activeUsers shouldBe 1
        }

        @Test
        fun `run an Application Query without a tenant if none is set`() {
            val app = open(multiTenant = true) { add(CountActiveUsersHandler()) }

            app.assertAppQuery(countUsers).isRefusedWith(TENANT_ERROR)
        }
    }

    @Test
    fun `set the tenant only for multi-tenant contexts`() {
        val handler = ActorProbe()
        val tenant = tenantId { value = "Tenant of the board" }
        val app = appBlackBox {
            add(boardBuilder(multiTenant = true))
            add(usersBuilder(multiTenant = false))
            add(handler)
        }.also { opened = it }

        app.withTenant(tenant)
            .receivesCommands(newCard("Draw"), logInUser { user = alice })
            .run(countUsers)

        handler.actors.single().tenantId shouldBe tenant
        app.context(BOARD).allEvents().single().actorContext().tenantId shouldBe tenant
        app.context(USERS).allEvents().first().actorContext().hasTenantId().shouldBeFalse()
    }

    @Test
    fun `refuse a tenant if the application has no multi-tenant contexts`() {
        val app = open()

        val failure = shouldThrow<IllegalStateException> {
            app.withTenant(tenantId { email = emailAddress { value = "tenant@example.com" } })
        }

        failure.message shouldContain "tenant@example.com"
    }

    @Test
    fun `pass the records of the application on to the log of its builder`() {
        val log = EventLog()
        val app = open { applicationLog = log }

        app.assertAppQuery(countUsers).isRefusedWith(UNSUPPORTED_REQUEST)

        log.events.single().shouldBeInstanceOf<UnsupportedRequestRejected>()
    }

    @Test
    fun `close the application, its environment, and the clients of the contexts`() {
        val environment = serverEnvironment {}
        val app = open { serverEnvironment = environment }
        val client = app.context(BOARD).clients().withMatchingTenant()
        app.isOpen.shouldBeTrue()

        app.close()

        app.isOpen.shouldBeFalse()
        environment.isOpen.shouldBeFalse()
        client.isOpen.shouldBeFalse()
        shouldThrow<StatusRuntimeException> { client.asGuest().run(countUsers) }
    }

    @Test
    fun `close the clients of the contexts even if the application fails to close`() {
        val failing = object : RepositoryThrowingExceptionOnClose() {
            override fun throwException() = error("The repository fails on purpose.")
        }
        val app = open { add(singleTenantContext("Failing") { add(failing) }) }
        val clients = listOf(BOARD, USERS).map { app.context(it).clients().withMatchingTenant() }

        val failure = shouldThrow<IllegalStateException> { app.close() }

        failure.message shouldContain "on purpose"
        clients.forEach { it.isOpen.shouldBeFalse() }
    }

    /**
     * Creates the black box over the application of the Board and the Users contexts.
     * The application is closed after the test.
     */
    private fun open(
        multiTenant: Boolean = false,
        configure: Application.Builder.() -> Unit = {}
    ): AppBlackBox = appBlackBox {
        add(boardBuilder(multiTenant))
        add(usersBuilder(multiTenant))
        configure()
    }.also { opened = it }
}

private val countUsers: CountActiveUsers.Query = CountActiveUsers.Query.getDefaultInstance()

private fun user(name: String): UserId = userId { value = name }

private fun newCard(title: String): CreateCard = createCard {
    id = cardId { uuid = newUuid() }
    this.title = title
}

private fun cardsWith(status: CardStatus): ReadBoardStats.Query =
    ReadBoardStats.Query.newBuilder()
        .setStatus(status)
        .build()

/**
 * Answers with the default response, and remembers who ran the queries.
 */
private class ActorProbe : AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>() {

    private val recorded = mutableListOf<ActorContext>()

    /**
     * The actor contexts of the executed queries, in the order of execution.
     */
    val actors: List<ActorContext> = recorded

    override fun execute(
        query: CountActiveUsers.Query,
        context: AppQueryContext
    ): CountActiveUsers.Response {
        recorded.add(context.actorContext)
        return CountActiveUsers.Response.getDefaultInstance()
    }
}

/**
 * Fails each query.
 */
private class FailingHandler :
    AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>() {

    override fun execute(
        query: CountActiveUsers.Query,
        context: AppQueryContext
    ): CountActiveUsers.Response = error(MESSAGE)

    companion object {
        const val MESSAGE = "The handler fails on purpose."
    }
}

/**
 * Removes the number of the active users from the answers to everyone but the given reader.
 */
private class OnlyFor(private val reader: UserId) : ReadSideFilter<CountActiveUsers.Response>() {

    override fun filter(
        message: CountActiveUsers.Response,
        context: ReadSideContext
    ): CountActiveUsers.Response? =
        if (context.actorContext.actor == reader) message else null
}

/**
 * Keeps the events of its records.
 */
private class EventLog : ApplicationLog {

    val events = mutableListOf<EventMessage>()

    override fun log(level: Level, message: () -> String) = Unit

    override fun logEvent(level: Level, event: () -> EventMessage) {
        events.add(event())
    }

    override fun logEvent(level: Level, message: () -> String, event: () -> EventMessage) {
        events.add(event())
    }
}
