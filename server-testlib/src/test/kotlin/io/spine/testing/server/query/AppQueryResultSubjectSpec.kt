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

package io.spine.testing.server.query

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.userId
import io.spine.testing.server.query.AppQueryResult.Answered
import io.spine.testing.server.query.AppQueryResult.Refused
import io.spine.testing.server.query.AppQueryResultSubject.Companion.assertResult
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`AppQueryResultSubject` should")
internal class AppQueryResultSubjectSpec {

    private val response = userId { value = "Alice" }
    private val answered = Answered(response)
    private val removed = Answered(null)
    private val refused = Refused(TENANT_ERROR, listOf("The tenant is not registered."))

    @Nested inner class
    `given a response` {

        @Test
        fun `provide the subject for it`() {
            assertResult(answered).hasResponseThat().isEqualTo(response)

            shouldThrow<AssertionError> {
                assertResult(answered).hasResponseThat().isEqualTo(userId { value = "Bob" })
            }
        }

        @Test
        fun `fail the other checks, showing the response`() {
            failureOf { assertResult(answered).hasNoResponse() } shouldContain "Alice"
            failureOf { assertResult(answered).isRefusedWith(TENANT_ERROR) } shouldContain "Alice"
        }
    }

    @Nested inner class
    `given no response` {

        @Test
        fun `accept it`() {
            assertResult(removed).hasNoResponse()
        }

        @Test
        fun `fail the other checks`() {
            val expected = "answered with no response"
            failureOf { assertResult(removed).hasResponseThat() } shouldContain expected
            failureOf { assertResult(removed).isRefusedWith(TENANT_ERROR) } shouldContain expected
        }
    }

    @Nested inner class
    `given a refusal` {

        @Test
        fun `accept its error case`() {
            assertResult(refused).isRefusedWith(TENANT_ERROR)
        }

        @Test
        fun `fail the other checks, telling the reason`() {
            val reason = "The tenant is not registered."
            failureOf { assertResult(refused).isRefusedWith(INTERNAL_ERROR) } shouldContain reason
            failureOf { assertResult(refused).hasResponseThat() } shouldContain reason
            failureOf { assertResult(refused).hasNoResponse() } shouldContain reason
        }
    }

    private fun failureOf(check: () -> Unit): String =
        shouldThrow<AssertionError> { check() }.message.orEmpty()
}
