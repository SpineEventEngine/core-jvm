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

import com.google.protobuf.Message
import io.grpc.StatusRuntimeException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.base.AppQueryMessage
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.Response
import io.spine.core.Responses.errorWith
import io.spine.core.response
import io.spine.core.tenantId
import io.spine.grpc.StreamObservers.errorCaseOf
import io.spine.protobuf.AnyPacker
import io.spine.test.client.FindTestEntities
import io.spine.test.client.TestEntityName
import io.spine.testing.core.given.GivenUserId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests how [ClientRequest.run] sends an Application Query, and what it makes of the answer.
 *
 * The suite uses a stub of the query service, to answer also in the ways in which
 * a server of this framework does not.
 */
@DisplayName("`ClientRequest`, running an Application Query, should")
internal class AppQueryRequestSpec {

    /**
     * The messages with which the stub of the query service answers.
     */
    private var answer = listOf<Message>()
    private val server = StubQueryServer { answer }
    private val query = FindTestEntities.Query.newBuilder()
        .setNamePrefix("A")
        .build()

    @AfterEach
    fun stopServer() = server.close()

    @Test
    fun `send the query on behalf of the user, and return the response`() {
        val user = GivenUserId.generated()
        val response = responseWith("Alpha", "Avocado")
        answer = listOf(response)

        server.client.onBehalfOf(user).run(query) shouldBe response

        val sent = server.executed.single()
        AnyPacker.unpack(sent.message) shouldBe query
        sent.context.actor shouldBe user
    }

    @Test
    fun `send the query on behalf of the tenant of the client`() {
        val tenant = tenantId { value = "Tenant of the client" }

        StubQueryServer(configureClient = { forTenant(tenant) }) { listOf() }.use { ofTenant ->
            ofTenant.client.asGuest().run(query)

            ofTenant.executed.single().context.tenantId shouldBe tenant
        }
    }

    @Test
    fun `return 'null' if the answer has no message`() {
        server.client.asGuest().run(query).shouldBeNull()
    }

    @Test
    fun `throw the error that the answer reports in its status`() {
        server.status = response { status = errorWith(TENANT_ERROR) }

        val failure = shouldThrow<StatusRuntimeException> {
            server.client.asGuest().run(query)
        }

        errorCaseOf(failure).shouldBePresent() shouldBe TENANT_ERROR
    }

    @Nested inner class
    `fail if the answer has` {

        @Test
        fun `no status`() {
            server.status = Response.getDefaultInstance()

            val error = shouldThrow<IllegalStateException> {
                server.client.asGuest().run(query)
            }

            error.message shouldContain "must have a status"
            error.message shouldContain "spine.test.queries.FindTestEntities.Query"
        }

        @Test
        fun `more than one message`() {
            answer = listOf(responseWith("Alpha"), responseWith("Avocado"))

            val error = shouldThrow<IllegalStateException> {
                server.client.asGuest().run(query)
            }

            error.message shouldContain "at most one message"
            error.message shouldContain "spine.test.queries.FindTestEntities.Query"
        }

        @Test
        fun `a message of a type other than the response of the query`() {
            answer = listOf(query)

            val error = shouldThrow<IllegalStateException> {
                server.client.asGuest().run(query)
            }

            error.message shouldContain "spine.test.queries.FindTestEntities.Response"
            error.message shouldContain "spine.test.queries.FindTestEntities.Query"
        }
    }

    @Test
    fun `refuse a message that has no 'Response' declared beside it, sending nothing`() {
        val error = shouldThrow<IllegalArgumentException> {
            server.client.asGuest().run(NotNested())
        }

        error.message shouldContain "spine.test.queries.TestEntityName"
        server.executed.size shouldBe 0
    }

    private fun responseWith(vararg names: String): FindTestEntities.Response =
        FindTestEntities.Response.newBuilder()
            .addAllName(names.toList())
            .build()

    /**
     * A message that claims to be the `Query` of an Application Query, though its type
     * is not nested in another one, and so it has no `Response` beside it.
     *
     * The generated code never has such a class: it is a stub for the check of the client.
     */
    private class NotNested :
        AppQueryMessage<TestEntityName>,
        Message by TestEntityName.getDefaultInstance()
}
