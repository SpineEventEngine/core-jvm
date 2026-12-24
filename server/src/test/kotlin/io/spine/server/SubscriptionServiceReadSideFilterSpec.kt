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

import com.google.protobuf.Message
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.client.EntityStateUpdate
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Targets.allOf
import io.spine.core.Ack
import io.spine.core.UserId
import io.spine.grpc.MemoizingObserver
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.protobuf.AnyPacker
import io.spine.server.given.ProjectFilterProbe
import io.spine.server.given.addingToName
import io.spine.server.given.failingOnProject
import io.spine.server.given.hidingProject
import io.spine.server.given.updates
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideOperation
import io.spine.server.stand.given.readSideFilter
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.ProjectId
import io.spine.test.aggregate.event.AggProjectCreated
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.testApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@MuteLogging
@DisplayName("`SubscriptionService`, given read-side filters, should")
internal class SubscriptionServiceReadSideFilterSpec {

    private val requests = TestActorRequestFactory(javaClass)
    private val hidden = ProjectId.generate()
    private val shown = ProjectId.generate()
    private var application: Application? = null
    private lateinit var context: BoundedContext
    private lateinit var service: SubscriptionService

    @AfterEach
    fun closeApplication() {
        application?.close()
    }

    @Nested inner class
    `for a subscription to an entity type` {

        @Test
        fun `tell that the entity matches no more, if a filter of the context removes its state`() {
            serve(ofContext = listOf(hidingProject(hidden)))
            val updates = subscribeTo(AggProject::class.java)

            create(hidden)

            val update = updates.stateUpdates().single()
            update.noLongerMatching shouldBe true
            update.hasState() shouldBe false
        }

        @Test
        fun `tell that the entity matches no more, if a filter of the application removes it`() {
            serve(ofApplication = listOf(hidingProject(hidden)))
            val updates = subscribeTo(AggProject::class.java)

            create(hidden, shown)

            val (first, second) = updates.stateUpdates()
            first.noLongerMatching shouldBe true
            second.project().id shouldBe shown
        }

        @Test
        fun `deliver the state as the filters of both places left it, the context first`() {
            serve(
                ofContext = listOf(addingToName("context")),
                ofApplication = listOf(addingToName("+application"))
            )
            val updates = subscribeTo(AggProject::class.java)

            create(shown)

            updates.stateUpdates().single().project().name shouldBe "context+application"
        }

        @Test
        fun `withhold the update if a filter fails, and deliver the next ones`() {
            serve(ofContext = listOf(failingOnProject(hidden)))
            val updates = subscribeTo(AggProject::class.java)

            create(hidden)
            updates.updates().shouldBeEmpty()

            create(shown)
            updates.stateUpdates().single().project().id shouldBe shown
            updates.error.shouldBeNull()
            updates.isCompleted shouldBe false
        }

        @Test
        fun `tell the filters of both places the subscription and the supplying context`() {
            val ofContext = ProjectFilterProbe()
            val ofApplication = ProjectFilterProbe()
            serve(ofContext = listOf(ofContext), ofApplication = listOf(ofApplication))
            val subscription = subscribed(AggProject::class.java)
            activate(subscription)

            create(shown)

            listOf(ofContext, ofApplication).forEach { probe ->
                val call = probe.contexts.single()
                val delivery = call.operation
                    .shouldBeInstanceOf<ReadSideOperation.SubscriptionDelivery>()
                delivery.subscription shouldBe subscription
                call.actorContext shouldBe subscription.topic.context
                call.producingContext shouldBe context.name()
            }
        }
    }

    @Nested inner class
    `for a subscription to an event type` {

        @Test
        fun `not deliver the event that a filter of the context removes`() {
            serve(ofContext = listOf(hidingCreationOf(hidden)))
            val updates = subscribeTo(AggProjectCreated::class.java)

            create(hidden, shown)

            updates.createdProjects() shouldContainExactly listOf(shown)
        }

        @Test
        fun `not deliver the event that a filter of the application removes`() {
            serve(ofApplication = listOf(hidingCreationOf(hidden)))
            val updates = subscribeTo(AggProjectCreated::class.java)

            create(hidden, shown)

            updates.createdProjects() shouldContainExactly listOf(shown)
        }

        @Test
        fun `tell the filters of both places who caused the event`() {
            val actors = mutableListOf<UserId?>()
            serve(
                ofContext = listOf(recordingActorsTo(actors)),
                ofApplication = listOf(recordingActorsTo(actors))
            )
            val updates = subscribeTo(AggProjectCreated::class.java)

            create(shown)

            updates.createdProjects() shouldContainExactly listOf(shown)
            actors shouldContainExactly listOf(requests.actor(), requests.actor())
        }
    }

    /**
     * Creates the application of one context of projects with the given filters, and
     * the service that serves its subscriptions.
     */
    private fun serve(
        ofContext: List<ReadSideFilter<*>> = listOf(),
        ofApplication: List<ReadSideFilter<*>> = listOf()
    ) {
        val projects = BoundedContextBuilder.assumingTests()
            .add(Given.ProjectAggregateRepository())
        ofContext.forEach { projects.addReadSideFilter(it) }
        val app = testApplication {
            add(projects)
            ofApplication.forEach { addReadSideFilter(it) }
        }
        application = app
        context = app.contexts().single()
        service = SubscriptionService.of(app)
    }

    /**
     * Creates the projects with the given IDs, one after another.
     */
    private fun create(vararg ids: ProjectId) {
        ids.forEach { id ->
            val command = requests.createCommand(Given.CommandMessage.createProject(id))
            val observer = memoizingObserver<Ack>()
            context.commandBus().post(command, observer)
            observer.firstResponse().status.hasOk() shouldBe true
        }
    }

    private fun subscribed(type: Class<out Message>): Subscription {
        val topic = requests.topic().forTargets(listOf(allOf(type)))
        val observer = memoizingObserver<Subscription>()
        service.subscribe(topic, observer)
        observer.error.shouldBeNull()
        return observer.firstResponse()
    }

    private fun activate(subscription: Subscription): MemoizingObserver<SubscriptionUpdate> {
        val observer = memoizingObserver<SubscriptionUpdate>()
        service.activate(subscription, observer)
        return observer
    }

    /**
     * Subscribes to all the messages of the given type, and activates the subscription.
     *
     * @return The observer of the updates of the subscription.
     */
    private fun subscribeTo(
        type: Class<out Message>
    ): MemoizingObserver<SubscriptionUpdate> = activate(subscribed(type))
}

/**
 * Creates a filter that removes the event telling that the project with the given ID
 * is created.
 */
private fun hidingCreationOf(id: ProjectId): ReadSideFilter<AggProjectCreated> =
    readSideFilter<AggProjectCreated> { event, _ -> if (event.projectId == id) null else event }

/**
 * Creates a filter that adds the users who caused the events to the given list, and passes
 * the events as they are.
 */
private fun recordingActorsTo(actors: MutableList<UserId?>): ReadSideFilter<AggProjectCreated> =
    readSideFilter<AggProjectCreated> { event, context ->
        actors += context.eventContext?.actorContext()?.actor
        event
    }

/**
 * Obtains the entity state updates of all the received updates, in the order of receiving.
 */
private fun MemoizingObserver<SubscriptionUpdate>.stateUpdates(): List<EntityStateUpdate> =
    responses().flatMap { it.entityUpdates.updateList }

/**
 * Obtains the IDs of the projects whose creation the received events tell about.
 */
private fun MemoizingObserver<SubscriptionUpdate>.createdProjects(): List<ProjectId> =
    responses()
        .flatMap { it.eventMessages() }
        .map { (it as AggProjectCreated).projectId }

/**
 * Obtains the state of the project that this update delivers.
 */
private fun EntityStateUpdate.project(): AggProject =
    AnyPacker.unpack(state, AggProject::class.java)
