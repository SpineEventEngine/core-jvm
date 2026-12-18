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

package io.spine.server.procman.given.pm

import io.spine.core.Subscribe
import io.spine.server.command.Assign
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.event.asA
import io.spine.server.event.asB
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import io.spine.server.tuple.EitherOf2
import io.spine.server.tuple.EitherOf3
import io.spine.test.procman.quiz.PmQuestionId
import io.spine.test.procman.quiz.PmQuiz
import io.spine.test.procman.quiz.PmQuizId
import io.spine.test.procman.quiz.PmQuizStats
import io.spine.test.procman.quiz.command.PmAnswerQuestion
import io.spine.test.procman.quiz.command.PmStartQuiz
import io.spine.test.procman.quiz.event.PmQuestionAnswered
import io.spine.test.procman.quiz.event.PmQuestionFailed
import io.spine.test.procman.quiz.event.PmQuestionSolved
import io.spine.test.procman.quiz.event.PmQuizFinished
import io.spine.test.procman.quiz.event.PmQuizStarted
import io.spine.test.procman.quiz.event.pmQuestionAnswered
import io.spine.test.procman.quiz.event.pmQuestionFailed
import io.spine.test.procman.quiz.event.pmQuestionSolved
import io.spine.test.procman.quiz.event.pmQuizFinished
import io.spine.test.procman.quiz.event.pmQuizStarted

/**
 * A quiz is started using [Start Quiz command][PmStartQuiz] that defines a question set, and
 * the question are answered using [Answer Question commands][PmAnswerQuestion].
 */
internal class QuizProcess(id: PmQuizId) : ProcessManager<PmQuizId, PmQuiz, PmQuiz.Builder>(id) {

    @Assign
    fun handle(command: PmStartQuiz): PmQuizStarted {
        alter {
            id = command.quiz
            addAllOpenQuestion(command.questionList)
        }
        return pmQuizStarted {
            quiz = command.quiz
            question.addAll(command.questionList)
        }
    }

    @Assign
    fun handle(command: PmAnswerQuestion): PmQuestionAnswered =
        pmQuestionAnswered {
            quiz = command.quiz
            answer = command.answer
        }

    @React
    fun on(event: PmQuizStarted): NoReaction {
        alter { id = event.quiz }
        return noReaction()
    }

    @React
    fun on(event: PmQuestionAnswered): EitherOf3<PmQuestionSolved, PmQuestionFailed, NoReaction> {
        val answer = event.answer
        val question = answer.question
        if (question.isClosed()) {
            return EitherOf3.withC(noReaction())
        }
        return if (answer.correct) {
            EitherOf3.withA(pmQuestionSolved {
                quiz = event.quiz
                this.question = question
            })
        } else {
            EitherOf3.withB(pmQuestionFailed {
                quiz = event.quiz
                this.question = question
            })
        }
    }

    private fun PmQuestionId.isClosed(): Boolean {
        val openQuestions = builder().openQuestionList
        val isOpen = openQuestions.contains(this)
        return !isOpen
    }

    @React
    fun on(event: PmQuestionSolved): EitherOf2<NoReaction, PmQuizFinished> {
        val question = event.question
        alter {
            removeOpenQuestion(question)
            addSolvedQuestion(question)
        }
        return onAnsweredQuestion()
    }

    @React
    fun on(event: PmQuestionFailed): EitherOf2<NoReaction, PmQuizFinished> {
        val question = event.question
        alter {
            removeOpenQuestion(question)
            addFailedQuestion(question)
        }
        return onAnsweredQuestion()
    }

    private fun PmQuiz.Builder.removeOpenQuestion(question: PmQuestionId) {
        val openQuestions = openQuestionList
        val index = openQuestions.indexOf(question)
        removeOpenQuestion(index)
    }

    private fun onAnsweredQuestion(): EitherOf2<NoReaction, PmQuizFinished> {
        return if (builder().openQuestionList.isEmpty()) {
            val loaded = select(PmQuizStats::class.java).findById(id())
            pmQuizFinished {
                quiz = id()
                loaded?.let {
                    stats = it
                }
            }.asB()
        } else {
            noReaction().asA()
        }
    }
}

internal class QuizStatsView: Projection<PmQuizId, PmQuizStats, PmQuizStats.Builder>() {

    @Subscribe
    fun on(event: PmQuizStarted) = alter {
        id = event.quiz
    }

    @Subscribe
    @Suppress("UNUSED_PARAMETER")
    fun on(event: PmQuestionAnswered) = alter {
        solvedQuestions += 1
    }

    @Subscribe
    @Suppress("UNUSED_PARAMETER")
    fun on(event: PmQuestionFailed) = alter {
        failedQuestions += 1
    }
}
