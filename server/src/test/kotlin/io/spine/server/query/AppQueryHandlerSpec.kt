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

package io.spine.server.query

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.base.AppQueryMessage
import io.spine.server.given.appQueryHandler
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.ReadBoardStats
import io.spine.test.client.app.ReadBoardStatsHandler
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`AppQueryHandler` should")
internal class AppQueryHandlerSpec {

    @Nested inner class
    `find the type of its queries in the type argument of` {

        @Test
        fun `its class`() {
            ReadBoardStatsHandler().queryType shouldBe
                    TypeName.of(ReadBoardStats.Query::class.java)
        }

        @Test
        fun `a superclass`() {
            SilentCounter().queryType shouldBe TypeName.of(CountActiveUsers.Query::class.java)
        }

        @Test
        fun `an anonymous class`() {
            val handler = appQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> {
                    _, _ -> CountActiveUsers.Response.getDefaultInstance()
            }

            handler.queryType shouldBe TypeName.of(CountActiveUsers.Query::class.java)
        }
    }

    @Test
    fun `refuse a class that names no generated class of query messages`() {
        val error = shouldThrow<IllegalStateException> {
            Generic<CountActiveUsers.Query, CountActiveUsers.Response>()
        }

        error.message shouldContain "`io.spine.server.query.AppQueryHandlerSpec.Generic`"
        error.message shouldContain AppQueryMessage::class.java.name
    }

    /**
     * A handler that names the types of its messages, and leaves the execution to
     * its subclasses.
     */
    private abstract class Counter :
        AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>()

    /**
     * A handler that gets its query type from the superclass.
     */
    private class SilentCounter : Counter() {

        override fun execute(
            query: CountActiveUsers.Query,
            context: AppQueryContext
        ): CountActiveUsers.Response = CountActiveUsers.Response.getDefaultInstance()
    }

    /**
     * A handler that leaves the types of its messages to the code that creates it, so
     * the class of the handler does not tell them.
     */
    private class Generic<Q : AppQueryMessage<R>, R : Message> : AppQueryHandler<Q, R>() {

        override fun execute(query: Q, context: AppQueryContext): R =
            error("The handler is never called.")
    }
}
