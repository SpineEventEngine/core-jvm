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

import com.google.protobuf.Message
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.logging.Level.Companion.ERROR
import io.spine.server.app.AppQueryExecutionFailed
import io.spine.server.given.BoardServer
import io.spine.server.given.errorCase
import io.spine.server.given.single
import io.spine.server.given.titles
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideOperation
import io.spine.server.stand.given.readSideFilter
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.app.ReadBoardStatsHandler
import io.spine.test.client.board.Card
import io.spine.testing.logging.mute.MuteLogging
import java.io.IOException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import io.spine.test.client.board.NAME as BOARD

/**
 * Tests which read-side filters get the messages of an Application Query: the entity states
 * that its handler reads, and its response.
 *
 * The application of the tests executes `ReadBoardStats`, whose response holds the cards
 * that the handler read.
 */
@MuteLogging
@DisplayName("`QueryService`, given an Application Query and read-side filters, should")
internal class QueryServiceAppQueryReadSideFilterSpec {

    private var server: BoardServer? = null

    @AfterEach
    fun closeServer() {
        server?.close()
    }

    @Nested inner class
    `pass the entity states that the handler reads` {

        @Test
        fun `through the filters of the context that supplies them`() {
            val board = serve(ofBoard = listOf(hidingCard("Secret")))
            board.createCard("Public")
            board.createCard("Secret")

            board.readStats().cardList.titles() shouldContainExactly listOf("Public")
        }

        @Test
        fun `telling the filters of the context the enclosing Application Query`() {
            val probe = CardProbe()
            val board = serve(ofBoard = listOf(probe))
            board.createCard("Card")
            val request = board.appQuery()

            board.execute(request)

            val call = probe.contexts.single()
            call.enclosingAppQuery shouldBe request
            val read = call.operation.shouldBeInstanceOf<ReadSideOperation.QueryExecution>()
            read.enclosingAppQuery shouldBe request
            call.actorContext.actor shouldBe request.context.actor
            call.producingContext.shouldNotBeNull().value shouldBe BOARD
        }

        @Test
        fun `past the filters of the application`() {
            val probe = CardProbe()
            val board = serve(ofApplication = listOf(probe))
            board.createCard("Card")

            board.readStats().cardList.titles() shouldContainExactly listOf("Card")

            probe.contexts.shouldBeEmpty()
        }
    }

    @Nested inner class
    `pass the response through the filters of the application` {

        @Test
        fun `giving the client the response as the filters return it`() {
            val users = 100L
            val changing = readSideFilter<ReadBoardStats.Response> { response, _ ->
                response.toBuilder()
                    .setActiveUsers(users)
                    .build()
            }
            val board = serve(ofApplication = listOf(changing))

            board.readStats().activeUsers shouldBe users
        }

        @Test
        fun `telling the filters the Application Query, and no context that supplies it`() {
            val probe = ResponseProbe()
            val board = serve(ofApplication = listOf(probe))
            val request = board.appQuery()

            board.execute(request)

            val call = probe.contexts.single()
            val execution = call.operation
                .shouldBeInstanceOf<ReadSideOperation.AppQueryExecution>()
            execution.appQuery shouldBe request
            call.actorContext shouldBe request.context
            call.producingContext.shouldBeNull()
            call.enclosingAppQuery.shouldBeNull()
            call.parent.shouldBeNull()
        }

        @Test
        fun `and the messages that it holds through the nested filters`() {
            val probe = CardProbe(nested = true)
            val hiding = hidingCard("Secret", nested = true)
            val board = serve(ofApplication = listOf(probe, hiding))
            board.createCard("Public")
            board.createCard("Secret")

            val stats = board.readStats()

            stats.cardList.titles() shouldContainExactly listOf("Public")
            probe.contexts shouldHaveSize 2
            probe.contexts.forEach { call ->
                call.parent.shouldBeInstanceOf<ReadBoardStats.Response>()
                call.field.shouldNotBeNull().name shouldBe "card"
                call.operation.shouldBeInstanceOf<ReadSideOperation.AppQueryExecution>()
            }
        }

        @Test
        fun `answering with no message if a filter removes the response`() {
            val removing = readSideFilter<ReadBoardStats.Response> { _, _ -> null }
            val board = serve(ofApplication = listOf(removing))

            val answer = board.execute(board.appQuery())

            answer.response.status.hasOk() shouldBe true
            answer.messageList.shouldBeEmpty()
        }

        @Test
        fun `answering a failure of a filter with the internal error, and recording it`() {
            val failing = readSideFilter<ReadBoardStats.Response> { _, _ ->
                error("The filter fails on purpose.")
            }
            val board = serve(ofApplication = listOf(failing))
            val request = board.appQuery()

            board.failToExecute(request).errorCase() shouldBe INTERNAL_ERROR

            val (level, failed) = board.log.single<AppQueryExecutionFailed>()
            level shouldBe ERROR
            failed.query shouldBe request
            failed.reason shouldContain "read-side filters"
        }

        @Test
        fun `recording a checked exception of a filter as a failure of the filters`() {
            val failing = readSideFilter<ReadBoardStats.Response> { _, _ ->
                throw IOException("The filter fails on purpose.")
            }
            val board = serve(ofApplication = listOf(failing))
            val request = board.appQuery()

            board.failToExecute(request).errorCase() shouldBe INTERNAL_ERROR

            board.log.single<AppQueryExecutionFailed>().second.shouldBlameFilters()
        }

        @Test
        fun `keeping the thread interrupted if a filter is interrupted`() {
            val interrupted = readSideFilter<ReadBoardStats.Response> { _, _ ->
                throw InterruptedException("The filter is interrupted on purpose.")
            }
            val board = serve(ofApplication = listOf(interrupted))
            val request = board.appQuery()

            val failure = try {
                board.failToExecute(request)
            } finally {
                // Clears the flag, so that the thread of the test is not left interrupted.
                Thread.interrupted() shouldBe true
            }

            failure.errorCase() shouldBe INTERNAL_ERROR
            board.log.single<AppQueryExecutionFailed>().second.shouldBlameFilters()
        }
    }

    @Test
    fun `keep the response away from the filters of the contexts`() {
        val probe = ResponseProbe(nested = true)
        val board = serve(ofBoard = listOf(probe))
        board.createCard("Card")

        board.readStats()

        probe.contexts.shouldBeEmpty()
    }

    /**
     * Creates the application that executes `ReadBoardStats`, with the given filters.
     * The application is closed after the test.
     *
     * @param ofBoard The read-side filters of the Board context.
     * @param ofApplication The read-side filters of the application.
     */
    private fun serve(
        ofBoard: List<ReadSideFilter<*>> = listOf(),
        ofApplication: List<ReadSideFilter<*>> = listOf()
    ): BoardServer {
        val result = BoardServer(ofBoard = ofBoard) {
            add(ReadBoardStatsHandler())
            ofApplication.forEach { addReadSideFilter(it) }
        }
        server = result
        return result
    }
}

/**
 * Asserts that this record tells that the read-side filters failed, and not the handler
 * of the Application Query.
 */
private fun AppQueryExecutionFailed.shouldBlameFilters() {
    reason shouldContain "read-side filters"
    error.message shouldContain "The read-side filter"
}

/**
 * Creates a filter that removes the cards with the given title.
 */
private fun hidingCard(title: String, nested: Boolean = false): ReadSideFilter<Card> =
    readSideFilter<Card>(nested) { card, _ -> if (card.title == title) null else card }

/**
 * A read-side filter that remembers the contexts of its calls, and passes the messages
 * as they are.
 *
 * The subclasses name the type of the messages.
 */
private abstract class Probe<M : Message>(nested: Boolean) : ReadSideFilter<M>(nested) {

    private val recorded = mutableListOf<ReadSideContext>()

    /**
     * The contexts of the calls, in the order of the calls.
     */
    val contexts: List<ReadSideContext> = recorded

    override fun filter(message: M, context: ReadSideContext): M {
        recorded.add(context)
        return message
    }
}

/**
 * A probe of the filtering of cards.
 */
private class CardProbe(nested: Boolean = false) : Probe<Card>(nested)

/**
 * A probe of the filtering of the responses of `ReadBoardStats`.
 */
private class ResponseProbe(nested: Boolean = false) : Probe<ReadBoardStats.Response>(nested)
