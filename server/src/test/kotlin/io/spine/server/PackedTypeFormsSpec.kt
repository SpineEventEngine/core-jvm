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

import com.google.protobuf.copy
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.spine.client.copy
import io.spine.core.Ack
import io.spine.core.copy
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.server.Given.CommandMessage.createProject
import io.spine.server.Given.ProjectAggregateRepository
import io.spine.server.given.BoardServer
import io.spine.server.given.only
import io.spine.test.aggregate.ProjectId
import io.spine.test.aggregate.command.AggCreateProject
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.client.app.CountActiveUsersHandler
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.testApplication
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks that the services find who serves a packed message by its type, whatever prefix
 * the type URL of the message has.
 *
 * Clients of earlier versions send the prefixes `type.spine.io` and `type.googleapis.com`.
 */
@DisplayName("The services should serve")
internal class PackedTypeFormsSpec {

    @ParameterizedTest(name = "a command with the type URL prefix `{0}`")
    @ValueSource(strings = ["p", "type.spine.io", "type.googleapis.com"])
    fun `a command`(prefix: String) {
        val requests = TestActorRequestFactory(javaClass)
        val project = ProjectId.generate()
        val command = requests.createCommand(createProject(project)).copy {
            message = message.copy { typeUrl = "$prefix/$CREATE_PROJECT" }
        }
        val observer = memoizingObserver<Ack>()
        val projects = ProjectAggregateRepository()

        testApplication {
            add(BoundedContextBuilder.assumingTests().add(projects))
        }.use {
            CommandService.of(it).post(command, observer)

            // The command is acknowledged before it is dispatched, so check the result too.
            projects.find(project).shouldBePresent()
        }

        observer.error.shouldBeNull()
        observer.responses() shouldHaveSize 1
        observer.firstResponse().status.hasOk() shouldBe true
    }

    @ParameterizedTest(name = "an Application Query with the type URL prefix `{0}`")
    @ValueSource(strings = ["p", "type.spine.io", "type.googleapis.com"])
    fun `an Application Query`(prefix: String) {
        BoardServer { add(CountActiveUsersHandler()) }.use { board ->
            board.logIn(users = 2)
            val query = board.appQuery(CountActiveUsers.Query.getDefaultInstance()).copy {
                message = message.copy { typeUrl = "$prefix/$COUNT_USERS" }
            }

            val answer = board.execute(query)

            answer.only<CountActiveUsers.Response>().count shouldBe 2
        }
    }

    private companion object {

        val CREATE_PROJECT: TypeName = TypeName.of(AggCreateProject::class.java)
        val COUNT_USERS: TypeName = TypeName.of(CountActiveUsers.Query::class.java)
    }
}
