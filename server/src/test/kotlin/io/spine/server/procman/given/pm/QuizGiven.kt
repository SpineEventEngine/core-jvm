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

import io.spine.base.Identifier
import io.spine.test.procman.quiz.PmAnswer
import io.spine.test.procman.quiz.PmQuestionId
import io.spine.test.procman.quiz.PmQuizId
import io.spine.test.procman.quiz.pmQuizId
import io.spine.test.procman.quiz.command.PmAnswerQuestion
import io.spine.test.procman.quiz.command.PmStartQuiz
import io.spine.test.procman.quiz.command.pmAnswerQuestion
import io.spine.test.procman.quiz.command.pmStartQuiz
import io.spine.test.procman.quiz.pmAnswer
import io.spine.test.procman.quiz.pmQuestionId

/**
 * Factory methods for creating test values.
 */
object QuizGiven {

    fun newQuizId(): PmQuizId = pmQuizId {
        id = Identifier.newUuid()
    }

    fun startQuiz(id: PmQuizId, problems: Iterable<PmQuestionId>): PmStartQuiz = pmStartQuiz {
        quiz = id
        question.addAll(problems)
    }

    fun answerQuestion(id: PmQuizId, answer: PmAnswer): PmAnswerQuestion = pmAnswerQuestion {
        quiz = id
        this.answer = answer
    }

    fun newQuestionId(): PmQuestionId =
        pmQuestionId {
            id = Identifier.newUuid()
        }

    @JvmOverloads
    fun newAnswer(
        id: PmQuestionId = newQuestionId(),
        correct: Boolean = true
    ): PmAnswer = pmAnswer {
        question = id
        this.correct = correct
    }
}
