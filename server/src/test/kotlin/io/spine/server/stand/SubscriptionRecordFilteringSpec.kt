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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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
import io.spine.core.Event
import io.spine.core.EventContext
import io.spine.core.RejectionEventContext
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
import io.spine.test.aggregate.command.copy
import io.spine.test.aggregate.copy
import io.spine.test.aggregate.rejection.Rejections.AggCannotStartArchivedProject
import io.spine.test.aggregate.rejection.aggCannotStartArchivedProject
import io.spine.test.event.ProjectCreated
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

            val event = callback.updates.single().eventUpdates.eventList.single()
            event.id shouldBe eventId
            AnyPacker.unpack(event.message) shouldBe original.copy { projectId = masked }
        }
    }

    @Nested inner class
    `for the context of an event, which here tells about a rejected command,` {

        private val subscription = subscription(allOf(AggCannotStartArchivedProject::class.java))
        private val command = aggStartProject { projectId = projectId("archived") }
        private val masked = command.copy { projectId = projectId("masked") }

        @Test
        @Suppress("DEPRECATION") // The deprecated field of the context may have the command.
        fun `filter the command in both fields that have it`() {
            val masking = readSideFilter<AggStartProject>(nested = true) { _, _ -> masked }
            val record = activeRecord(subscription, masking)

            record.update(rejectionOf(command))

            val rejection = callback.singleEvent().context.rejection
            AnyPacker.unpack(rejection.command.message) shouldBe masked
            AnyPacker.unpack(rejection.commandMessage) shouldBe masked
        }

        @Test
        fun `not give the command to a filter that handles only returned messages`() {
            val forReturned = readSideFilter<AggStartProject> { _, _ -> masked }
            val record = activeRecord(subscription, forReturned)
            val rejection = rejectionOf(command)

            record.update(rejection)

            callback.singleEvent() shouldBe rejection.outerObject()
        }

        @Test
        fun `tell a filter which message holds the command, and in which field`() {
            val calls = mutableListOf<ReadSideContext>()
            val recording = readSideFilter<AggStartProject>(nested = true) { command, context ->
                calls.add(context)
                command
            }
            val record = activeRecord(subscription, recording)

            record.update(rejectionOf(command))

            calls.map { it.field } shouldContainExactly listOf(
                ReadSideField("command_message"),
                ReadSideField("message")
            )
            calls[0].parent.shouldBeInstanceOf<RejectionEventContext>()
            calls[1].parent.shouldBeInstanceOf<Command>()
        }

        @Test
        fun `give the context to a filter as a message that the event holds`() {
            val calls = mutableListOf<ReadSideContext>()
            val recording = readSideFilter<EventContext>(nested = true) { context, call ->
                calls.add(call)
                context
            }
            val record = activeRecord(subscription, recording)
            val rejection = rejectionOf(command)

            record.update(rejection)

            val call = calls.first()
            call.parent shouldBe rejection.outerObject()
            call.field shouldBe ReadSideField("context")
        }

        @Test
        fun `take a message that a filter removes out of the context`() {
            val removing = readSideFilter<Command>(nested = true) { _, _ -> null }
            val record = activeRecord(subscription, removing)

            record.update(rejectionOf(command))

            val event = callback.singleEvent()
            event.context.rejection.hasCommand() shouldBe false
            event.hasMessage() shouldBe true
        }

        @Test
        fun `take the context that a filter removes out of the event`() {
            val removing = readSideFilter<EventContext>(nested = true) { _, _ -> null }
            val record = activeRecord(subscription, removing)

            record.update(rejectionOf(command))

            val event = callback.singleEvent()
            event.hasContext() shouldBe false
            event.hasMessage() shouldBe true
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
 * The context of the event has the command in both fields that may have it: in the current
 * one, and in the deprecated one.
 */
@Suppress("DEPRECATION") // The deprecated field is filled on purpose.
private fun rejectionOf(message: AggStartProject): EventEnvelope {
    val rejected = TestActorRequestFactory(SubscriptionRecordFilteringSpec::class.java)
        .createCommand(message)
    val rejectionContext = rejectionEventContext {
        command = rejected
        commandMessage = rejected.message
    }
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
     * Obtains the only event of the last received update.
     */
    fun singleEvent(): Event =
        received.last().eventUpdates.eventList.single()
}
