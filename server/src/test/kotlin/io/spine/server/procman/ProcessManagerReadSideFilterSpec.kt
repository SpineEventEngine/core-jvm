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

package io.spine.server.procman

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.CommandMessage
import io.spine.core.tenantId
import io.spine.core.userId
import io.spine.server.BoundedContextBuilder
import io.spine.server.multiTenantContext
import io.spine.server.procman.given.pm.QuizGiven.answerQuestion
import io.spine.server.procman.given.pm.QuizGiven.newAnswer
import io.spine.server.procman.given.pm.QuizGiven.newQuestionId
import io.spine.server.procman.given.pm.QuizGiven.newQuizId
import io.spine.server.procman.given.pm.QuizGiven.startQuiz
import io.spine.server.procman.given.pm.QuizProcess
import io.spine.server.procman.given.pm.QuizStatsReader
import io.spine.server.procman.given.pm.QuizStatsView
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideOperation
import io.spine.server.stand.given.readSideFilter
import io.spine.test.procman.quiz.PmQuizStats
import io.spine.test.procman.quiz.copy
import io.spine.test.procman.quiz.event.PmQuizFinished
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.blackbox.BlackBox
import io.spine.testing.server.testApplication
import io.spine.time.ZoneId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests which read-side filters get the entity states that a process manager reads with
 * `select()`, and what the filters learn about the read.
 *
 * The context of the tests is multi-tenant, so the tests also check that the process manager
 * reads the entity states of the tenant of the signal.
 */
@DisplayName("`ProcessManager`, given read-side filters, should")
internal class ProcessManagerReadSideFilterSpec {

    private val actor = userId { value = "Sender of the quiz commands" }
    private val tenant = tenantId { value = "Tenant of the quiz" }
    private val zone = ZoneId.newBuilder()
        .setValue("Europe/Lisbon")
        .build()
    private val quiz = newQuizId()
    private val questions = List(3) { newQuestionId() }
    private var box: BlackBox? = null

    @AfterEach
    fun closeContext() {
        box?.close()
    }

    @Nested inner class
    `read entity states on behalf of the actor of` {

        @Test
        fun `the event that it reacts to`() {
            val probe = StatsFilterProbe()
            val quizzes = quizzes(ofContext = listOf(probe))

            quizzes.receivesCommands(solvingTheQuiz())

            probe.contexts.single() shouldTellTheReaderOf quizzes
        }

        @Test
        fun `the command that it handles`() {
            val probe = StatsFilterProbe()
            val quizzes = quizzes(ofContext = listOf(probe)) {
                add(QuizStatsReader::class.java)
            }
            val commands = listOf(
                startQuiz(quiz, questions),
                answerQuestion(quiz, newAnswer(questions.first()))
            )

            quizzes.receivesCommands(commands)

            probe.contexts.single() shouldTellTheReaderOf quizzes
        }
    }

    @Test
    fun `read the entity states of the tenant of the signal that it handles`() {
        val quizzes = quizzes()

        quizzes.receivesCommands(solvingTheQuiz())

        quizzes.finishedQuizzes().single().stats.solvedQuestions shouldBe questions.size
    }

    @Test
    fun `get an entity state as a filter of its context returns it`() {
        val failures = 100
        val changing = readSideFilter<PmQuizStats> { stats, _ ->
            stats.copy { failedQuestions = failures }
        }
        val quizzes = quizzes(ofContext = listOf(changing))

        quizzes.receivesCommands(solvingTheQuiz())

        quizzes.finishedQuizzes().single().stats.failedQuestions shouldBe failures
    }

    @Test
    fun `read without the filters of the application`() {
        val ofContext = StatsFilterProbe()
        val ofApplication = StatsFilterProbe()
        val quizzes = quizzes(ofContext = listOf(ofContext), ofApplication = listOf(ofApplication))

        quizzes.receivesCommands(solvingTheQuiz())

        ofContext.contexts shouldHaveSize 1
        ofApplication.contexts.shouldBeEmpty()
    }

    @Test
    @MuteLogging
    fun `fail to handle the signal if a filter of its context fails`() {
        val failing = readSideFilter<PmQuizStats> { _, _ -> error("The filter fails on purpose.") }
        val quizzes = quizzes(ofContext = listOf(failing)).tolerateFailures()

        quizzes.receivesCommands(solvingTheQuiz())

        quizzes.finishedQuizzes().shouldBeEmpty()
    }

    /**
     * Creates the application of one multi-tenant context of quizzes with the given filters,
     * and the black box that sends commands to the context on behalf of the [actor].
     *
     * @param ofContext The read-side filters of the context.
     * @param ofApplication The read-side filters of the application.
     * @param addProcess Adds the process manager of the context, [QuizProcess] by default.
     */
    private fun quizzes(
        ofContext: List<ReadSideFilter<*>> = listOf(),
        ofApplication: List<ReadSideFilter<*>> = listOf(),
        addProcess: BoundedContextBuilder.() -> Unit = { add(QuizProcess::class.java) }
    ): BlackBox {
        val quizzes = testApplication {
            add(multiTenantContext("Quizzes") {
                addProcess()
                add(QuizStatsView::class.java)
                ofContext.forEach { addReadSideFilter(it) }
            })
            ofApplication.forEach { addReadSideFilter(it) }
        }
        val result = BlackBox.from(quizzes)
            .withTenant(tenant)
            .withActor(actor)
            .`in`(zone)
        box = result
        return result
    }

    /**
     * Obtains the commands that start the [quiz] and answer all of its questions correctly.
     *
     * [QuizProcess] reads the statistics of the quiz once, when it reacts to the event
     * telling that the last question is solved.
     */
    private fun solvingTheQuiz(): List<CommandMessage> = buildList {
        add(startQuiz(quiz, questions))
        addAll(questions.map { answerQuestion(quiz, newAnswer(it)) })
    }

    /**
     * Asserts that the filter got the read of a query made on behalf of the [actor], and
     * the name of the context of the given black box as the supplier of the state.
     */
    private infix fun ReadSideContext.shouldTellTheReaderOf(quizzes: BlackBox) {
        operation.shouldBeInstanceOf<ReadSideOperation.QueryExecution>()
        actorContext.actor shouldBe actor
        actorContext.tenantId shouldBe tenant
        actorContext.zoneId shouldBe zone
        producingContext shouldBe quizzes.name()
    }
}

/**
 * Obtains the messages of the events telling that a quiz is finished, which the context
 * of this black box emitted.
 */
private fun BlackBox.finishedQuizzes(): List<PmQuizFinished> =
    assertEvents()
        .withType(PmQuizFinished::class.java)
        .actual()
        .map { it.message.unpack(PmQuizFinished::class.java) }

/**
 * A read-side filter that remembers the contexts of its calls, and passes the statistics
 * of quizzes as they are.
 */
private class StatsFilterProbe : ReadSideFilter<PmQuizStats>() {

    private val recorded = mutableListOf<ReadSideContext>()

    /**
     * The contexts of the calls, in the order of the calls.
     */
    val contexts: List<ReadSideContext> = recorded

    override fun filter(message: PmQuizStats, context: ReadSideContext): PmQuizStats {
        recorded.add(context)
        return message
    }
}
