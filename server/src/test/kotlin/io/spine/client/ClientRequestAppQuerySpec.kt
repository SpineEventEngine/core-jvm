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

package io.spine.client

import io.grpc.StatusRuntimeException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.base.Identifier.newUuid
import io.spine.core.ActorContext
import io.spine.core.Ack
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.tenantId
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.server.Application
import io.spine.server.BoundedContextBuilder
import io.spine.server.given.appQueryHandler
import io.spine.server.given.cardsWith
import io.spine.server.given.errorCase
import io.spine.server.given.titles
import io.spine.server.stand.given.readSideFilter
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.app.ReadBoardStatsHandler
import io.spine.test.client.board.CardStatus.DONE
import io.spine.test.client.board.CardStatus.OPEN
import io.spine.test.client.board.cardId
import io.spine.test.client.board.command.createCard
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.core.given.GivenUserId
import io.spine.testing.logging.mute.MuteLogging
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import io.spine.test.client.board.NAME as BOARD
import io.spine.test.client.board.builder as board
import io.spine.test.client.users.builder as users

/**
 * Tests the way of an Application Query from a client to the handler in the application of
 * a server, and the way of the response back.
 *
 * The application is multi-tenant. It has the handler of the `ReadBoardStats` queries, and
 * the handler of the `CountActiveUsers` queries, whose response a read-side filter of
 * the application removes.
 */
@MuteLogging
@DisplayName("`ClientRequest`, running an Application Query on a server, should")
internal class ClientRequestAppQuerySpec : AbstractClientTest() {

    private val tenant = tenantId { value = "Tenant of the client" }
    private val user = GivenUserId.generated()

    /**
     * The actor contexts of the `CountActiveUsers` queries that the handler got.
     */
    private val counted = CopyOnWriteArrayList<ActorContext>()

    override fun contexts(): List<BoundedContextBuilder> =
        listOf(board(multiTenant = true), users(multiTenant = true))

    override fun configure(application: Application.Builder) {
        application.add(ReadBoardStatsHandler())
        application.add(
            appQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> { _, context ->
                counted += context.actorContext
                CountActiveUsers.Response.getDefaultInstance()
            }
        )
        application.addReadSideFilter(
            readSideFilter<CountActiveUsers.Response> { _, _ -> null }
        )
    }

    override fun newClientBuilder(serverName: String): Client.Builder =
        super.newClientBuilder(serverName).forTenant(tenant)

    @Test
    fun `return the response that the handler makes of the data of the tenant`() {
        application().tenantIndex().keep(tenant)
        createCard("Read me")

        val response = client().onBehalfOf(user).run(cardsWith(OPEN))

        response.shouldNotBeNull().cardList.titles() shouldContainExactly listOf("Read me")
        client().onBehalfOf(user).run(cardsWith(DONE)).shouldNotBeNull().cardCount shouldBe 0
    }

    @Test
    fun `tell the handler the user and the tenant`() {
        application().tenantIndex().keep(tenant)

        client().onBehalfOf(user).run(CountActiveUsers.Query.getDefaultInstance())

        val reader = counted.single()
        reader.actor shouldBe user
        reader.tenantId shouldBe tenant
    }

    @Test
    fun `return 'null' if a read-side filter removes the response`() {
        application().tenantIndex().keep(tenant)

        client().onBehalfOf(user)
            .run(CountActiveUsers.Query.getDefaultInstance())
            .shouldBeNull()

        counted.size shouldBe 1
    }

    @Test
    fun `fail with the error case of the server if the query is refused`() {
        application().tenantIndex().keep(tenant)
        val noStatus = ReadBoardStats.Query.getDefaultInstance()

        val error = shouldThrow<StatusRuntimeException> {
            client().onBehalfOf(user).run(noStatus)
        }

        error.errorCase() shouldBe INVALID_REQUEST
    }

    @Test
    fun `fail with the tenant error if the tenant is not registered in the application`() {
        val error = shouldThrow<StatusRuntimeException> {
            client().onBehalfOf(user).run(CountActiveUsers.Query.getDefaultInstance())
        }

        error.errorCase() shouldBe TENANT_ERROR
        counted.size shouldBe 0
    }

    /**
     * Puts a card with the given title on the board of the [tenant].
     */
    private fun createCard(title: String) {
        val command = TestActorRequestFactory(javaClass, tenant).createCommand(createCard {
            id = cardId { uuid = newUuid() }
            this.title = title
        })
        val observer = memoizingObserver<Ack>()
        application().contexts()
            .single { it.name().value == BOARD }
            .commandBus()
            .post(command, observer)
        observer.firstResponse().status.hasOk() shouldBe true
    }
}
