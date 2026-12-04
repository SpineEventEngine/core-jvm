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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.spine.core.ActorContext
import io.spine.core.TenantId
import io.spine.core.tenantId
import io.spine.server.given.BoardServer
import io.spine.server.given.appQueryHandler
import io.spine.server.given.cardsWith
import io.spine.server.given.only
import io.spine.server.given.titles
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.CountActiveUsersHandler
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.app.ReadBoardStatsHandler
import io.spine.test.client.board.CardStatus.DONE
import io.spine.test.client.board.CardStatus.OPEN
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests how the service executes Application Queries with the handlers of its application.
 */
@DisplayName("`QueryService`, given an Application Query, should")
internal class QueryServiceAppQuerySpec {

    private var server: BoardServer? = null

    @AfterEach
    fun closeServer() {
        server?.close()
    }

    @Test
    fun `answer with the response of the handler, which reads from two contexts`() {
        val board = serve { add(ReadBoardStatsHandler()) }
        board.createCard("Draw")
        board.createCard("Build")
        board.createCard("Ship", done = true)
        board.logIn(users = 2)

        val answer = board.execute(board.appQuery(cardsWith(OPEN)))

        answer.response.status.hasOk() shouldBe true
        answer.messageList shouldHaveSize 1
        val stats = answer.only<ReadBoardStats.Response>()
        stats.cardList.titles() shouldContainExactly listOf("Build", "Draw")
        stats.activeUsers shouldBe 2
    }

    @Test
    fun `give the handler the query message and the actor context of the request`() {
        val queries = mutableListOf<ReadBoardStats.Query>()
        val actors = mutableListOf<ActorContext>()
        val board = serve {
            add(appQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> { query, context ->
                queries.add(query)
                actors.add(context.actorContext)
                ReadBoardStats.Response.getDefaultInstance()
            })
        }
        val request = board.appQuery(cardsWith(DONE))

        board.execute(request)

        queries shouldContainExactly listOf(cardsWith(DONE))
        actors shouldContainExactly listOf(request.context)
    }

    @Test
    fun `pass each query to the handler of its type`() {
        val board = serve {
            add(ReadBoardStatsHandler())
            add(CountActiveUsersHandler())
        }
        board.createCard("Draw")
        board.logIn(users = 3)
        val counting = board.appQuery(CountActiveUsers.Query.getDefaultInstance())

        board.execute(counting).only<CountActiveUsers.Response>().count shouldBe 3
        board.readStats(OPEN).cardList.titles() shouldContainExactly listOf("Draw")
    }

    @Test
    fun `call the handler once for a query`() {
        var calls = 0
        val board = serve {
            add(appQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> { _, _ ->
                calls++
                CountActiveUsers.Response.getDefaultInstance()
            })
        }

        board.execute(board.appQuery(CountActiveUsers.Query.getDefaultInstance()))

        calls shouldBe 1
    }

    @Test
    fun `write nothing to the log of the application for an executed query`() {
        val board = serve { add(ReadBoardStatsHandler()) }

        board.readStats(OPEN)

        board.log.records.shouldBeEmpty()
        board.boardProblems.events.shouldBeEmpty()
        board.usersProblems.events.shouldBeEmpty()
    }

    @Nested inner class
    `in a multi-tenant application` {

        private val ours = tenantId { value = "Our tenant" }
        private val theirs = tenantId { value = "Their tenant" }

        @Test
        fun `read the entity states of the tenant of the query`() {
            val board = serve(multiTenant = true, tenant = ours) { add(ReadBoardStatsHandler()) }
            val neighbours = board.requestsOf(theirs)
            board.createCard("Ours")
            board.logIn(users = 1)
            board.createCard("Theirs", by = neighbours)
            board.logIn(users = 4, by = neighbours)

            val our = board.readStats(OPEN)
            val their = board.readStats(OPEN, by = neighbours)

            our.cardList.titles() shouldContainExactly listOf("Ours")
            our.activeUsers shouldBe 1
            their.cardList.titles() shouldContainExactly listOf("Theirs")
            their.activeUsers shouldBe 4
        }

        @Test
        fun `tell the handler the tenant of the query`() {
            val actors = mutableListOf<ActorContext>()
            val board = serve(multiTenant = true, tenant = ours) {
                add(appQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> { _, ctx ->
                    actors.add(ctx.actorContext)
                    CountActiveUsers.Response.getDefaultInstance()
                })
            }

            board.execute(board.appQuery(CountActiveUsers.Query.getDefaultInstance()))

            actors.single().tenantId shouldBe ours
        }
    }

    /**
     * Creates the application of the Board and the Users contexts, which is closed after
     * the test.
     */
    private fun serve(
        multiTenant: Boolean = false,
        tenant: TenantId? = null,
        configure: Application.Builder.() -> Unit
    ): BoardServer {
        val result = BoardServer(multiTenant, tenant, configure = configure)
        server = result
        return result
    }
}
