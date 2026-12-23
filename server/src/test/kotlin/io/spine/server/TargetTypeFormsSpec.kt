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

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Topic
import io.spine.client.copy
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.Given.CommandMessage.createProject
import io.spine.server.Given.ProjectAggregateRepository
import io.spine.server.given.updates
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.ProjectId
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.testApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks that the services read the type of a target from a type name, and from the type URLs
 * that clients of earlier versions send.
 */
@DisplayName("The services should read the target type of")
internal class TargetTypeFormsSpec {

    private val requests = TestActorRequestFactory(javaClass)
    private lateinit var application: Application

    @BeforeEach
    fun createApplication() {
        application = testApplication {
            add(BoundedContextBuilder.assumingTests().add(ProjectAggregateRepository()))
        }
    }

    @AfterEach
    fun closeApplication() {
        application.close()
    }

    @ParameterizedTest(name = "a query, if its target type is `{0}`")
    @ValueSource(
        strings = [
            AGG_PROJECT,
            "p/$AGG_PROJECT",
            "type.spine.io/$AGG_PROJECT",
            "type.googleapis.com/$AGG_PROJECT"
        ]
    )
    fun `a query`(type: String) {
        postCreateProject()
        val query: Query = requests.query().all(AggProject::class.java).copy {
            target = target.copy { this.type = type }
        }
        val observer = memoizingObserver<QueryResponse>()

        QueryService.of(application).read(query, observer)

        observer.error.shouldBeNull()
        observer.firstResponse().messageList shouldHaveSize 1
    }

    @ParameterizedTest(name = "a topic, if its target type is `{0}`")
    @ValueSource(
        strings = [
            AGG_PROJECT,
            "p/$AGG_PROJECT",
            "type.spine.io/$AGG_PROJECT",
            "type.googleapis.com/$AGG_PROJECT"
        ]
    )
    fun `a topic`(type: String) {
        val service = SubscriptionService.of(application)
        val requested = requests.topic().allOf(AggProject::class.java)
        val topic: Topic = requested.copy {
            target[0] = requested.getTarget(0).copy { this.type = type }
        }
        val subscribed = memoizingObserver<Subscription>()
        val updates = memoizingObserver<SubscriptionUpdate>()

        service.subscribe(topic, subscribed)
        subscribed.error.shouldBeNull()
        service.activate(subscribed.firstResponse(), updates)
        postCreateProject()

        updates.error.shouldBeNull()
        updates.updates() shouldHaveSize 1
    }

    private fun postCreateProject() {
        val command = requests.createCommand(createProject(ProjectId.generate()))
        application.contexts()
            .single()
            .commandBus()
            .post(command, noOpObserver())
    }

    private companion object {

        /**
         * The type name of [AggProject].
         */
        const val AGG_PROJECT = "spine.test.aggregate.AggProject"
    }
}
