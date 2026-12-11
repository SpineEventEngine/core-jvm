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

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.client.AppQueryResponse
import io.spine.core.userId
import io.spine.protobuf.AnyPacker.pack
import io.spine.testing.server.query.AppQueryResult.Answered
import io.spine.validation.NonValidated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`AppQueryResult` should")
internal class AppQueryResultSpec {

    private val alice = userId { value = "Alice" }
    private val bob = userId { value = "Bob" }

    @Nested inner class
    `obtain the answer` {

        @Test
        fun `with the response of a reply`() {
            Answered.of(replyWith(alice)).response shouldBe alice
        }

        @Test
        fun `with no response, if the reply has no message`() {
            Answered.of(replyWith()).response.shouldBeNull()
        }
    }

    @Test
    fun `refuse a reply of several messages`() {
        val exception = shouldThrow<IllegalStateException> {
            Answered.of(replyWith(alice, bob))
        }

        exception.message shouldContain "2 messages"
    }

    private fun replyWith(vararg messages: Message): @NonValidated AppQueryResponse =
        AppQueryResponse.newBuilder()
            .addAllMessage(messages.map { pack(it) })
            .buildPartial()
}
