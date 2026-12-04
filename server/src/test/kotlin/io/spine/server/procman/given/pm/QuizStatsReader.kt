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

import io.spine.server.command.Assign
import io.spine.server.procman.ProcessManager
import io.spine.test.procman.quiz.PmQuiz
import io.spine.test.procman.quiz.PmQuizId
import io.spine.test.procman.quiz.PmQuizStats
import io.spine.test.procman.quiz.command.PmAnswerQuestion
import io.spine.test.procman.quiz.command.PmStartQuiz
import io.spine.test.procman.quiz.event.PmQuestionAnswered
import io.spine.test.procman.quiz.event.PmQuizStarted
import io.spine.test.procman.quiz.event.pmQuestionAnswered
import io.spine.test.procman.quiz.event.pmQuizStarted

/**
 * A process of a quiz that reads the statistics of the quiz when it handles
 * the [command][PmAnswerQuestion] to answer a question.
 *
 * [QuizProcess] reads the statistics when it reacts to an event. This process reads them
 * from a method that handles a command.
 */
internal class QuizStatsReader(id: PmQuizId) :
    ProcessManager<PmQuizId, PmQuiz, PmQuiz.Builder>(id) {

    @Assign
    fun handle(command: PmStartQuiz): PmQuizStarted {
        alter { id = command.quiz }
        return pmQuizStarted {
            quiz = command.quiz
            question.addAll(command.questionList)
        }
    }

    @Assign
    fun handle(command: PmAnswerQuestion): PmQuestionAnswered {
        select(PmQuizStats::class.java).findById(command.quiz)
        return pmQuestionAnswered {
            quiz = command.quiz
            answer = command.answer
        }
    }
}
