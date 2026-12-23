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

import com.google.protobuf.Message
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.EventMessage
import io.spine.base.Identifier
import io.spine.client.EntityId
import io.spine.client.EntityStateUpdate
import io.spine.client.Filters.all
import io.spine.client.Filters.eq
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Targets.allOf
import io.spine.client.Targets.composeTarget
import io.spine.core.Command
import io.spine.core.EventContext
import io.spine.core.copy
import io.spine.core.event
import io.spine.core.eventId
import io.spine.core.rejectionEventContext
import io.spine.protobuf.AnyPacker
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectCreatedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectId
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectWithName
import io.spine.server.stand.given.SubscriptionRecordTestEnv.stateChangedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscription
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscriptionProjectId
import io.spine.server.stand.given.readSideFilter
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.command.AggStartProject
import io.spine.test.aggregate.command.aggStartProject
import io.spine.test.aggregate.copy
import io.spine.test.aggregate.rejection.Rejections.AggCannotStartArchivedProject
import io.spine.test.aggregate.rejection.aggCannotStartArchivedProject
import io.spine.test.event.ProjectCreated
import io.spine.test.event.ProjectId
import io.spine.test.event.copy
import io.spine.test.event.projectCreated
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`SubscriptionRecord` with read-side filters should")
internal class SubscriptionRecordFilteringSpec {

    private val callback = UpdateCollector()

    @Nested inner class
    `for an update of an entity state` {

        private val subscription = subscription()

        @Test
        fun `tell that the entity matches no more, if the state is removed`() {
            val record = activeRecord(subscription, hidingProjects(SECRET))
            val secret = projectWithName(SECRET)

            record.update(changedTo(secret))

            val update = callback.singleStateUpdate()
            update.noLongerMatching shouldBe true
            update.hasState() shouldBe false
            val entityId = AnyPacker.unpack(update.id).shouldBeInstanceOf<EntityId>()
            entityId.id shouldBe Identifier.pack(secret.id)
        }

        @Test
        fun `deliver the state as the filters changed it`() {
            val renaming = readSideFilter<AggProject> { project, _ ->
                project.copy { name = "Renamed" }
            }
            val record = activeRecord(subscription, renaming)
            val project = projectWithName("Original")

            record.update(changedTo(project))

            val update = callback.singleStateUpdate()
            AnyPacker.unpack(update.state) shouldBe project.copy { name = "Renamed" }
        }

        @Test
        fun `deliver the state as it is if the filters change nothing`() {
            val record = activeRecord(subscription, hidingProjects(SECRET))
            val project = projectWithName("Public")

            record.update(changedTo(project))

            AnyPacker.unpack(callback.singleStateUpdate().state) shouldBe project
        }

        @Test
        fun `not call the filters for an update that has no state`() {
            val matching = "Matching"
            val byName = subscription(
                composeTarget(AggProject::class.java, null, setOf(all(eq("name", matching))))
            )
            var calls = 0
            val counting = readSideFilter<AggProject> { project, _ ->
                calls++
                project
            }
            val record = activeRecord(byName, counting)
            val before = projectWithName(matching)
            val after = before.copy { name = "Renamed" }

            record.update(stateChangedEnvelope(before.id, before, after))

            val update = callback.singleStateUpdate()
            update.noLongerMatching shouldBe true
            update.hasState() shouldBe false
            calls shouldBe 0
        }

        @Test
        fun `tell the filters the subscription`() {
            val operations = mutableListOf<ReadSideOperation>()
            val recording = readSideFilter<AggProject> { project, context ->
                operations.add(context.operation)
                project
            }
            val record = activeRecord(subscription, recording)

            record.update(changedTo(projectWithName("Public")))

            val delivery = operations.single()
                .shouldBeInstanceOf<ReadSideOperation.SubscriptionDelivery>()
            delivery.subscription shouldBe subscription
            delivery.actorContext shouldBe subscription.topic.context
        }

        @Test
        fun `give the filters no event context`() {
            val contexts = mutableListOf<EventContext?>()
            val recording = readSideFilter<AggProject> { project, context ->
                contexts += context.eventContext
                project
            }
            val record = activeRecord(subscription, recording)

            record.update(changedTo(projectWithName("Public")))

            contexts shouldContainExactly listOf(null)
        }

        @Test
        @MuteLogging
        fun `withhold the update if a filter fails, and deliver the next ones`() {
            val failing = readSideFilter<AggProject> { project, _ ->
                check(project.name != SECRET) { "The filter fails on purpose." }
                project
            }
            val record = activeRecord(subscription, failing)
            val next = projectWithName("Public")

            record.update(changedTo(projectWithName(SECRET)))
            callback.updates.shouldBeEmpty()

            record.update(changedTo(next))
            AnyPacker.unpack(callback.singleStateUpdate().state) shouldBe next
        }
    }

    @Nested inner class
    `for an update of an event` {

        private val subscription = subscription(allOf(ProjectCreated::class.java))
        private val eventId = eventId { value = "filtered-event" }

        @Test
        fun `not deliver the event whose message is removed`() {
            val removing = readSideFilter<ProjectCreated> { _, _ -> null }
            val record = activeRecord(subscription, removing)

            record.update(projectCreatedEnvelope(eventId))

            callback.updates.shouldBeEmpty()
        }

        @Test
        fun `deliver the event with the message as the filters changed it`() {
            val masked = subscriptionProjectId("masked")
            val masking = readSideFilter<ProjectCreated> { event, _ ->
                event.copy { projectId = masked }
            }
            val record = activeRecord(subscription, masking)
            val original = projectCreated { projectId = subscriptionProjectId("original") }

            record.update(projectCreatedEnvelope(eventId, original))

            callback.singleEvent() shouldBe original.copy { projectId = masked }
        }

        @Test
        fun `give the filters the context of the event`() {
            val contexts = mutableListOf<EventContext?>()
            val recording = readSideFilter<ProjectCreated> { event, context ->
                contexts += context.eventContext
                event
            }
            val record = activeRecord(subscription, recording)
            val event = projectCreatedEnvelope(eventId)

            record.update(event)

            contexts shouldContainExactly listOf(event.context())
        }

        @Test
        fun `give the context of the event to the filters of the messages that it holds`() {
            val contexts = mutableListOf<EventContext?>()
            val recording = readSideFilter<ProjectId>(nested = true) { id, context ->
                contexts += context.eventContext
                id
            }
            val record = activeRecord(subscription, recording)
            val event = projectCreatedEnvelope(eventId)

            record.update(event)

            contexts shouldContainExactly listOf(event.context())
        }

        @Test
        fun `let a filter remove the event by its context`() {
            val event = projectCreatedEnvelope(eventId)
            val causedBy = event.context().actorContext().actor
            val removing = readSideFilter<ProjectCreated> { message, context ->
                val actor = context.eventContext?.actorContext()?.actor
                if (actor == causedBy) null else message
            }
            val record = activeRecord(subscription, removing)

            record.update(event)

            callback.updates.shouldBeEmpty()
        }

        @Test
        fun `not filter the context of the event as a message`() {
            val calls = mutableListOf<Message>()
            val ofContexts = readSideFilter<EventContext>(nested = true) { context, _ ->
                calls += context
                context
            }
            val ofCommands = readSideFilter<Command>(nested = true) { command, _ ->
                calls += command
                command
            }
            val rejections = subscription(allOf(AggCannotStartArchivedProject::class.java))
            val record = activeRecord(rejections, ofContexts, ofCommands)
            val rejection = rejectionOf(aggStartProject { projectId = projectId("archived") })

            record.update(rejection)

            callback.singleEvent() shouldBe rejection.message()
            calls.shouldBeEmpty()
        }
    }

    @Test
    fun `stay known by the callback it is activated with`() {
        val record = activeRecord(subscription(), hidingProjects(SECRET))

        record.isActivatedWith(callback) shouldBe true
    }

    @Test
    fun `tell the callback it is activated with about the cancellation`() {
        val record = activeRecord(subscription(), hidingProjects(SECRET))

        record.notifyCancelled()

        callback.cancellations shouldBe 1
    }

    /**
     * Creates the record of the given subscription with the given filters, and activates
     * it with the callback of the test.
     */
    private fun activeRecord(
        subscription: Subscription,
        vararg filters: ReadSideFilter<*>
    ): SubscriptionRecord {
        val record = SubscriptionRecord.of(
            subscription,
            SubscriptionRecord.allTargetsOf(subscription),
            ReadSideFilters.of(filters.toList())
        )
        record.activate(callback) shouldBe true
        return record
    }

    private companion object {

        /**
         * The name of the project that the filters of the test do not let through.
         */
        const val SECRET = "Secret"
    }
}

/**
 * Creates a filter that removes the projects with the given name.
 */
private fun hidingProjects(name: String): ReadSideFilter<AggProject> =
    readSideFilter<AggProject> { project, _ -> if (project.name == name) null else project }

/**
 * Creates the event telling that a project with the default state got the given state.
 */
private fun changedTo(state: AggProject): EventEnvelope =
    stateChangedEnvelope(state.id, AggProject.getDefaultInstance(), state)

/**
 * Creates the event telling that the given command is rejected.
 *
 * The context of the event has the command.
 */
private fun rejectionOf(message: AggStartProject): EventEnvelope {
    val rejected = TestActorRequestFactory(SubscriptionRecordFilteringSpec::class.java)
        .createCommand(message)
    val rejectionContext = rejectionEventContext { command = rejected }
    val occurred = event {
        id = GivenEvent.someId()
        this.message = AnyPacker.pack(
            aggCannotStartArchivedProject { projectId = message.projectId }
        )
        context = GivenEvent.context().copy { rejection = rejectionContext }
    }
    return EventEnvelope.of(occurred)
}

/**
 * Remembers the updates it gets, and counts the cancellations.
 */
private class UpdateCollector : SubscriptionCallback {

    private val received = mutableListOf<SubscriptionUpdate>()

    /**
     * The received updates, in the order of receiving.
     */
    val updates: List<SubscriptionUpdate> = received

    var cancellations = 0
        private set

    override fun accept(update: SubscriptionUpdate) {
        received.add(update)
    }

    override fun onCancelled() {
        cancellations++
    }

    /**
     * Obtains the only entity state update of the last received update.
     */
    fun singleStateUpdate(): EntityStateUpdate =
        received.last().entityUpdates.updateList.single()

    /**
     * Obtains the message of the only event of the last received update.
     */
    fun singleEvent(): EventMessage =
        received.last().eventMessages().single()
}
