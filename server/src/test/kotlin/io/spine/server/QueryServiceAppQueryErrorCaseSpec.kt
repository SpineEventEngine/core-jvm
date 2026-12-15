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

import com.google.protobuf.ByteString
import com.google.protobuf.Message
import com.google.protobuf.any
import io.grpc.Status.Code.INVALID_ARGUMENT
import io.grpc.StatusRuntimeException
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.client.AppQuery
import io.spine.core.ErrorCase
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.TenantId
import io.spine.core.tenantId
import io.spine.logging.Level.Companion.ERROR
import io.spine.logging.Level.Companion.WARNING
import io.spine.protobuf.AnyPacker
import io.spine.server.app.AppQueryExecutionFailed
import io.spine.server.app.RequestOfUnregisteredTenantRejected
import io.spine.server.app.UnsupportedRequestRejected
import io.spine.server.given.BoardServer
import io.spine.server.given.appQueryHandler
import io.spine.server.given.cardsWith
import io.spine.server.given.errorCase
import io.spine.server.given.single
import io.spine.server.query.AppQueryHandler
import io.spine.server.tenant.TenantIndex
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.projection.BankAccount
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import io.spine.type.TypeName
import io.spine.validation.NonValidated
import java.io.IOException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import com.google.protobuf.Any as AnyProto

/**
 * Tests what the service answers to an Application Query that it does not execute, and
 * what it writes to the log of the application.
 */
@MuteLogging
@DisplayName("`QueryService` should")
internal class QueryServiceAppQueryErrorCaseSpec {

    /**
     * The number of the calls to the handler of [server].
     */
    private var calls = 0
    private var server: BoardServer? = null

    @AfterEach
    fun closeServer() {
        server?.close()
    }

    @Nested inner class
    `refuse an Application Query, writing the reason as text, if the type of its message` {

        @ParameterizedTest(name = "cannot be read, as in `{0}`")
        @ValueSource(strings = ["", " ", "p/", "type.spine.io/ "])
        fun `cannot be read`(typeUrl: String) {
            val board = serve()
            val query = board.appQuery().withType(typeUrl)

            board.refusalOf(query) shouldBe INVALID_REQUEST

            board.onlyTextRecord() shouldContain "The type of the request cannot be read"
        }

        @Test
        fun `is unknown to the server`() {
            val board = serve()
            val query = board.appQuery().withType("type.spine.io/spine.test.NoSuchQuery")

            board.refusalOf(query) shouldBe UNSUPPORTED_REQUEST

            board.onlyTextRecord() shouldContain query.id.value
        }

        @Test
        fun `is written without a slash, whether the server knows it or not`() {
            val known = TypeName.of(ReadBoardStats.Query::class.java).value()

            listOf("nonsense", known).forEach { name ->
                withClue(name) {
                    serve().use { board ->
                        val query = board.appQuery().withType(name)

                        board.refusalOf(query) shouldBe UNSUPPORTED_REQUEST

                        board.onlyTextRecord() shouldContain query.id.value
                    }
                }
            }
        }
    }

    @Nested inner class
    `refuse an Application Query, writing it to the log, if` {

        @Test
        fun `the type of its message is internal`() {
            val board = serve()
            val query = board.appQuery().withMessage(BankAccount.getDefaultInstance())

            board.refusalOf(query) shouldBe UNSUPPORTED_REQUEST

            val (level, rejected) = board.log.single<UnsupportedRequestRejected>()
            level shouldBe WARNING
            rejected.request.appQuery shouldBe query
            rejected.reason shouldContain
                    "The type `${TypeName.of(BankAccount::class.java)}` is internal."
        }

        @Test
        fun `the application has no handler for it`() {
            val board = serve()
            val query = board.appQuery(CountActiveUsers.Query.getDefaultInstance())

            board.refusalOf(query) shouldBe UNSUPPORTED_REQUEST

            val (level, rejected) = board.log.single<UnsupportedRequestRejected>()
            level shouldBe WARNING
            rejected.request.appQuery shouldBe query
            rejected.reason shouldContain "no handler"
            rejected.reason shouldContain
                    "`${TypeName.of(CountActiveUsers.Query::class.java)}`"
        }

        @Test
        fun `its tenant is not registered in the application`() {
            val board = serve(multiTenant = true)
            val stranger = tenantId { value = "Not registered" }
            val query = board.appQuery(by = TestActorRequestFactory(javaClass, stranger))

            board.refusalOf(query) shouldBe TENANT_ERROR

            val (_, rejected) = board.log.single<RequestOfUnregisteredTenantRejected>()
            rejected.request.appQuery shouldBe query
            rejected.tenant shouldBe stranger
            rejected.hasContext() shouldBe false
        }

        @Test
        fun `it has a tenant, and the application has no multi-tenant contexts`() {
            val board = serve()
            val tenant = tenantId { value = "Tenant of a single-tenant application" }
            val query = board.appQuery(by = TestActorRequestFactory(javaClass, tenant))

            board.refusalOf(query) shouldBe TENANT_ERROR

            val (level, rejected) = board.log.single<RequestOfUnregisteredTenantRejected>()
            level shouldBe WARNING
            rejected.request.appQuery shouldBe query
            rejected.tenant shouldBe tenant
            rejected.hasContext() shouldBe false
            rejected.reason shouldContain "no multi-tenant"
        }
    }

    @Test
    fun `not ask the tenant index of an application that has no multi-tenant contexts`() {
        val board = serve { tenantIndex = FailingTenantIndex() }
        val tenant = tenantId { value = "Tenant that no index is asked about" }
        val query = board.appQuery(by = TestActorRequestFactory(javaClass, tenant))

        // If the index were asked, its failure would give `INTERNAL_ERROR`.
        board.refusalOf(query) shouldBe TENANT_ERROR

        board.log.single<RequestOfUnregisteredTenantRejected>()
    }

    @Nested inner class
    `refuse an Application Query as invalid, writing the reason as text, if` {

        @Test
        fun `it has no ID`() {
            val board = serve()
            val query = board.appQuery().toBuilder()
                .clearId()
                .buildPartial()

            board.refusalOf(query) shouldBe INVALID_REQUEST

            board.onlyTextRecord() shouldContain "id"
        }

        @Test
        fun `it has no actor context`() {
            val board = serve()
            val query = board.appQuery().toBuilder()
                .clearContext()
                .buildPartial()

            board.refusalOf(query) shouldBe INVALID_REQUEST

            board.onlyTextRecord() shouldContain "context"
        }

        @Test
        fun `its message cannot be unpacked`() {
            val board = serve()
            // A field of the length-delimited type, which is longer than the rest of the data.
            val truncated = ByteString.copyFrom(byteArrayOf(0x0A, 0x7F))
            val query = board.appQuery().withMessage(
                AnyPacker.pack(cardsWith()).toBuilder()
                    .setValue(truncated)
                    .build()
            )

            board.refusalOf(query) shouldBe INVALID_REQUEST

            board.onlyTextRecord() shouldContain "cannot be unpacked"
        }

        @Test
        fun `its message breaks the constraints of its type`() {
            val board = serve()
            val noStatus = ReadBoardStats.Query.getDefaultInstance()
            val query = board.appQuery().withMessage(noStatus)

            board.refusalOf(query) shouldBe INVALID_REQUEST

            board.onlyTextRecord() shouldContain "status"
        }
    }

    @Test
    fun `answer a failure of the handler with the internal error, and record it`() {
        val failing = appQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> { _, _ ->
            error("The handler fails on purpose.")
        }
        val board = serve(failing)
        val query = board.appQuery()

        board.failToExecute(query).errorCase() shouldBe INTERNAL_ERROR

        val (level, failed) = board.log.single<AppQueryExecutionFailed>()
        level shouldBe ERROR
        failed.query shouldBe query
        failed.error.type shouldBe IllegalStateException::class.java.canonicalName
        failed.error.message shouldBe "The handler fails on purpose."
        failed.reason shouldContain failing.javaClass.name
    }

    @Test
    fun `answer a checked exception of the handler with the internal error, and record it`() {
        val failing = appQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> { _, _ ->
            throw IOException("The handler cannot read its file.")
        }
        val board = serve(failing)
        val query = board.appQuery()

        board.failToExecute(query).errorCase() shouldBe INTERNAL_ERROR

        val (level, failed) = board.log.single<AppQueryExecutionFailed>()
        level shouldBe ERROR
        failed.query shouldBe query
        failed.error.type shouldBe IOException::class.java.canonicalName
        failed.reason shouldContain failing.javaClass.name
    }

    @Test
    fun `keep the thread interrupted if the handler was interrupted`() {
        val interrupted = appQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> { _, _ ->
            throw InterruptedException("Stop.")
        }
        val board = serve(interrupted)

        val error: Throwable
        val interruptedAfter: Boolean
        try {
            error = board.failToExecute(board.appQuery())
        } finally {
            // `Thread.interrupted()` also clears the flag, for the code that runs on
            // this thread after the test.
            interruptedAfter = Thread.interrupted()
        }

        interruptedAfter shouldBe true
        error.errorCase() shouldBe INTERNAL_ERROR
        val (_, failed) = board.log.single<AppQueryExecutionFailed>()
        failed.error.type shouldBe InterruptedException::class.java.canonicalName
    }

    @Test
    fun `fail a call with a status that tells only the error case`() {
        val board = serve()
        val query = board.appQuery(CountActiveUsers.Query.getDefaultInstance())

        val error = board.failToExecute(query)

        error.shouldBeInstanceOf<StatusRuntimeException>()
        error.status.code shouldBe INVALID_ARGUMENT
        error.status.description.isNullOrEmpty() shouldBe true
    }

    /**
     * Creates the application whose handler of `ReadBoardStats` counts its calls, unless
     * another handler is given.
     *
     * The created application is closed after the test.
     *
     * @param configure Sets up the application further.
     */
    private fun serve(
        handler: AppQueryHandler<*, *> = countingHandler(),
        multiTenant: Boolean = false,
        configure: Application.Builder.() -> Unit = {}
    ): BoardServer {
        val result = BoardServer(multiTenant) {
            add(handler)
            configure()
        }
        server = result
        return result
    }

    /**
     * Executes the given query, expecting the service to refuse it before the handler
     * is called.
     *
     * @return The error case of the refusal.
     */
    private fun BoardServer.refusalOf(query: AppQuery): ErrorCase {
        val error = failToExecute(query)
        calls shouldBe 0
        return error.errorCase()
    }

    private fun countingHandler(): AppQueryHandler<*, *> =
        appQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response> { _, _ ->
            calls++
            ReadBoardStats.Response.getDefaultInstance()
        }
}

/**
 * A tenant index that fails when it is asked about the tenants.
 *
 * An application without multi-tenant contexts creates no tenant index, so its services
 * must not ask for one.
 */
private class FailingTenantIndex : TenantIndex {

    override fun keep(id: TenantId): Unit = fail()

    override fun all(): Set<TenantId> = fail()

    override fun isOpen(): Boolean = true

    override fun close() = Unit

    private fun fail(): Nothing =
        error("An application without multi-tenant contexts must not ask its tenant index.")
}

/**
 * Obtains the copy of this request with the given message packed in it.
 */
private fun AppQuery.withMessage(message: Message): @NonValidated AppQuery {
    val packed = if (message is AnyProto) message else AnyPacker.pack(message)
    return toBuilder()
        .setMessage(packed)
        .buildPartial()
}

/**
 * Obtains the copy of this request whose packed message has the given type URL,
 * and no content.
 */
private fun AppQuery.withType(typeUrl: String): @NonValidated AppQuery =
    withMessage(any { this.typeUrl = typeUrl })

/**
 * Obtains the message of the only record of the log, which must have no event, and
 * the level of a warning.
 */
private fun BoardServer.onlyTextRecord(): String {
    val record = log.records.single()
    record.level shouldBe WARNING
    record.event.shouldBeNull()
    boardProblems.events.shouldBeEmpty()
    usersProblems.events.shouldBeEmpty()
    return record.message.shouldNotBeNull()
}
