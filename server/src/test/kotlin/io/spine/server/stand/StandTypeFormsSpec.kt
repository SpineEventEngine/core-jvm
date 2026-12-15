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

package io.spine.server.stand

import com.google.protobuf.copy
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Target
import io.spine.client.Targets.allOf
import io.spine.client.copy
import io.spine.core.copy
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.protobuf.pack
import io.spine.server.aggregate.given.repo.ProjectAggregateRepository
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectCreatedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectWithName
import io.spine.server.stand.given.SubscriptionRecordTestEnv.stateChangedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscription
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.system.server.event.EntityStateChanged
import io.spine.system.server.event.copy
import io.spine.test.aggregate.AggProject
import io.spine.test.event.ProjectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks that a subscription gets its updates whether the types in the subscription and
 * in the event are written as plain names, or as type URLs with any prefix.
 */
@DisplayName("`Stand` should pass to a subscription")
internal class StandTypeFormsSpec {

    private val stand = Stand.newBuilder().build().apply {
        registerTypeSupplier(ProjectAggregateRepository())
    }
    private val updates = mutableListOf<SubscriptionUpdate>()

    @ParameterizedTest(name = "an event, if the target type is `{0}`")
    @ValueSource(
        strings = [
            PROJECT_CREATED,
            "p/$PROJECT_CREATED",
            "type.spine.io/$PROJECT_CREATED",
            "type.googleapis.com/$PROJECT_CREATED"
        ]
    )
    fun `an event, by the target type`(targetType: String) {
        subscribeTo(allOf(ProjectCreated::class.java).copy { type = targetType })

        stand.receive(projectCreated())

        updates shouldHaveSize 1
    }

    @ParameterizedTest(name = "an event packed with the type URL `{0}`")
    @ValueSource(
        strings = [
            "p/$PROJECT_CREATED",
            "type.spine.io/$PROJECT_CREATED",
            "type.googleapis.com/$PROJECT_CREATED"
        ]
    )
    fun `an event, by its type URL`(eventUrl: String) {
        subscribeTo(allOf(ProjectCreated::class.java))
        val event = projectCreated().outerObject()

        stand.receive(EventEnvelope.of(event.copy {
            message = message.copy { typeUrl = eventUrl }
        }))

        updates shouldHaveSize 1
    }

    @ParameterizedTest(name = "an entity state, if the target type is `{0}`")
    @ValueSource(
        strings = [
            AGG_PROJECT,
            "p/$AGG_PROJECT",
            "type.spine.io/$AGG_PROJECT",
            "type.googleapis.com/$AGG_PROJECT"
        ]
    )
    fun `an entity state, by the target type`(targetType: String) {
        subscribeTo(allOf(AggProject::class.java).copy { type = targetType })

        stand.receive(projectChanged())

        updates shouldHaveSize 1
    }

    @ParameterizedTest(name = "an entity state, if the system event has the type `{0}`")
    @ValueSource(
        strings = [
            AGG_PROJECT,
            "p/$AGG_PROJECT",
            "type.spine.io/$AGG_PROJECT",
            "type.googleapis.com/$AGG_PROJECT"
        ]
    )
    fun `an entity state, by the type in the system event`(entityType: String) {
        subscribeTo(allOf(AggProject::class.java))
        val event = projectChanged()
        val changed = event.message() as EntityStateChanged

        stand.receive(EventEnvelope.of(event.outerObject().copy {
            message = changed.copy {
                entity = entity.copy { typeName = entityType }
            }.pack()
        }))

        updates shouldHaveSize 1
    }

    @Test
    fun `nothing after it is cancelled`() {
        val subscription = subscribeTo(allOf(ProjectCreated::class.java))
        stand.receive(projectCreated())
        updates shouldHaveSize 1
        updates.clear()

        stand.cancel(subscription, noOpObserver())
        stand.receive(projectCreated())

        updates.shouldBeEmpty()
    }

    /**
     * Creates and activates a subscription to the given target, which collects [updates].
     */
    private fun subscribeTo(target: Target): Subscription {
        val subscription = subscription(target)
        stand.subscribe(subscription, setOf(0))
        stand.activate(
            subscription,
            callback = { updates.add(it) },
            responseObserver = noOpObserver()
        )
        return subscription
    }

    private companion object {

        /**
         * The type name of [ProjectCreated].
         */
        const val PROJECT_CREATED = "spine.test.event.ProjectCreated"

        /**
         * The type name of [AggProject].
         */
        const val AGG_PROJECT = "spine.test.aggregate.AggProject"
    }
}

/**
 * Passes the given event to the event listener of this `Stand`.
 */
private fun Stand.receive(event: EventEnvelope) = eventListener().accept(event)

private fun projectCreated(): EventEnvelope = projectCreatedEnvelope(GivenEvent.someId())

private fun projectChanged(): EventEnvelope {
    val project = projectWithName("Subscribed")
    return stateChangedEnvelope(project.id, AggProject.getDefaultInstance(), project)
}
