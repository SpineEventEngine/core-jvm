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

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.shouldBe
import io.spine.server.query.AppQueryContext
import io.spine.server.query.AppQueryHandler
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.CountActiveUsersHandler
import io.spine.test.client.app.ReadBoardStatsHandler
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The check of duplicate handlers of Application Queries should")
internal class DuplicateAppQueryHandlerSpec {

    /**
     * The applications built by the current case, closed after it.
     */
    private val built = mutableListOf<Application>()

    @AfterEach
    fun closeApplications() {
        built.forEach(Application::closeIfOpen)
        built.clear()
    }

    @Test
    fun `reject two handlers of one query type, naming the type and both handlers`() {
        val error = shouldThrow<DuplicateAppQueryHandlerException> {
            applicationOf(CountActiveUsersHandler(), AnotherCounter())
        }

        error.message shouldBe "The Application Queries of the type" +
                " `spine.test.client.app.CountActiveUsers.Query` cannot be executed by more" +
                " than one handler: `${CountActiveUsersHandler::class.java.name}`," +
                " `io.spine.server.DuplicateAppQueryHandlerSpec.AnotherCounter`." +
                " Add one handler of this type to the application."
    }

    @Test
    fun `reject a handler added twice`() {
        val handler = CountActiveUsersHandler()

        shouldThrow<DuplicateAppQueryHandlerException> {
            applicationOf(handler, handler)
        }
    }

    @Test
    fun `build no context, and leave the environment free, if a query type is rejected`() {
        val projects = Given.ProjectAggregateRepository()
        val environment = serverEnvironment {}

        shouldThrow<DuplicateAppQueryHandlerException> {
            application {
                serverEnvironment = environment
                add(BoundedContext.singleTenant("Projects").add(projects))
                add(CountActiveUsersHandler())
                add(AnotherCounter())
            }
        }

        projects.isRegistered.shouldBeFalse()
        shouldNotThrowAny {
            application {
                serverEnvironment = environment
                add(BoundedContext.singleTenant("Projects"))
            }.also(built::add)
        }
    }

    @Test
    fun `allow handlers of distinct query types`() {
        shouldNotThrowAny {
            applicationOf(CountActiveUsersHandler(), ReadBoardStatsHandler())
        }
    }

    @Test
    fun `allow one query type in two applications`() {
        applicationOf(CountActiveUsersHandler())

        shouldNotThrowAny {
            applicationOf(AnotherCounter())
        }
    }

    private fun applicationOf(vararg handlers: AppQueryHandler<*, *>): Application =
        application {
            serverEnvironment = serverEnvironment {}
            add(BoundedContext.singleTenant("Board"))
            handlers.forEach { add(it) }
        }.also(built::add)

    /**
     * One more handler of the `CountActiveUsers` queries.
     */
    private class AnotherCounter :
        AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>() {

        override fun execute(
            query: CountActiveUsers.Query,
            context: AppQueryContext
        ): CountActiveUsers.Response = CountActiveUsers.Response.getDefaultInstance()
    }
}
