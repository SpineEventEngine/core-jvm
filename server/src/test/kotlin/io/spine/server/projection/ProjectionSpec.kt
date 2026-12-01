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

package io.spine.server.projection

import com.google.common.collect.ImmutableList
import com.google.common.truth.extensions.proto.ProtoTruth.assertThat
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.base.Identifier.newUuid
import io.spine.base.Time.currentTime
import io.spine.core.Versions
import io.spine.core.eventId
import io.spine.core.messageId
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.BoundedContextBuilder
import io.spine.server.DefaultRepository
import io.spine.server.entity.given.Given
import io.spine.server.projection.given.EntitySubscriberProjection
import io.spine.server.projection.given.NoDefaultOptionProjection
import io.spine.server.projection.given.NoDefaultOptionProjection.ACCEPTED_VALUE
import io.spine.server.projection.given.SavedString
import io.spine.server.projection.given.SavingProjection
import io.spine.server.projection.given.savedString
import io.spine.server.projection.given.dispatch.ProjectionEventDispatcher.dispatch
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.server.type.given.GivenEvent.withMessage
import io.spine.system.server.DiagnosticMonitor
import io.spine.system.server.event.entityStateChanged
import io.spine.test.projection.Project
import io.spine.test.projection.ProjectId
import io.spine.test.projection.ProjectTaskNames
import io.spine.test.projection.copy
import io.spine.test.projection.project
import io.spine.test.projection.projectId
import io.spine.test.projection.projectTaskNames
import io.spine.test.projection.task
import io.spine.test.projection.taskId
import io.spine.test.projection.event.int32Imported
import io.spine.test.projection.event.stringImported
import io.spine.testing.TestValues.random
import io.spine.testing.TestValues.randomString
import io.spine.testing.server.TestEventFactory
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Projection` should")
internal class ProjectionSpec {

    private val eventFactory = TestEventFactory.newInstance(ProjectionSpec::class.java)

    private lateinit var projection: SavingProjection

    @BeforeEach
    fun setUp() {
        val stringId = newUuid()
        projection = Given.projectionOfClass(SavingProjection::class.java)
            .withId(stringId)
            .withVersion(1)
            .withState(
                savedString {
                    id = stringId
                    value = "Initial state"
                }
            )
            .build()
    }

    @Test
    fun `handle events`() {
        val stringEvent = stringImported { value = newUuid() }
        val strEvt = eventFactory.createEvent(stringEvent)
        dispatch(projection, stringEvent, strEvt.context())
        projection.changed() shouldBe true
        projection.state().value shouldContain stringEvent.value

        val integerEvent = int32Imported { value = 42 }
        val intEvt = eventFactory.createEvent(integerEvent)
        dispatch(projection, integerEvent, intEvt.context())
        projection.changed() shouldBe true
        projection.state().value shouldContain integerEvent.value.toString()
    }

    @Test
    fun `receive entity state updates`() {
        val projId = newId()
        val newTask = task {
            taskId = taskId { id = random(1, 1_000) }
            title = "test task " + random(42)
        }
        val projectName = "test project name " + randomString()
        val aggregateState = project {
            id = projId
            name = projectName
            status = Project.Status.STARTED
            task.add(newTask)
        }
        val previousAggState = aggregateState.copy { name = "Old $projectName" }
        val entityId = messageId {
            typeUrl = aggregateState.typeUrl().value()
            id = pack(projId)
            version = Versions.zero()
        }
        val causeId = eventId { value = newUuid() }
        val systemEvent = entityStateChanged {
            entity = entityId
            oldState = pack(previousAggState)
            newState = pack(aggregateState)
            when_ = currentTime()
            signalId.add(
                messageId {
                    id = pack(causeId)
                    typeUrl = "example.org/example.test.Event"
                }
            )
        }
        val projection = EntitySubscriberProjection(projId)
        dispatch(projection, withMessage(systemEvent))
        projection.state() shouldBe projectTaskNames {
            projectId = projId
            this.projectName = projectName
            taskName.add(newTask.title)
        }
    }

    @Test
    fun `ignore an update of an entity state that no subscriber accepts`() {
        val repository = EntitySubscriberProjection.Repository()
        val monitor = DiagnosticMonitor()
        val context = BoundedContextBuilder.assumingTests()
            .add(repository)
            .addEventDispatcher(monitor)
            .build()
        context.use {
            // `EntitySubscriberProjection` subscribes to the states of `Project` only.
            val otherState = savedString { value = randomString() }
            val systemEvent = entityStateChanged {
                entity = messageId {
                    typeUrl = otherState.typeUrl().value()
                    id = pack(newId())
                    version = Versions.zero()
                }
                newState = pack(otherState)
                when_ = currentTime()
                signalId.add(
                    messageId {
                        id = pack(eventId { value = newUuid() })
                        typeUrl = "example.org/example.test.Event"
                    }
                )
            }
            val envelope = EventEnvelope.of(withMessage(systemEvent))
            val endpoint =
                ProjectionEndpoint.of<ProjectId, EntitySubscriberProjection, ProjectTaskNames>(
                    repository,
                    envelope
                )

            val outcome = endpoint.dispatchTo(newId())

            outcome.hasIgnored() shouldBe true
            monitor.handlerFailureEvents().shouldBeEmpty()
        }
    }

    @Test
    fun `ignore an event that no subscriber accepts, reporting no handler failure`() {
        @Suppress("UNCHECKED_CAST")
        val repository = DefaultRepository.of(SavingProjection::class.java)
                as ProjectionRepository<String, SavingProjection, SavedString>
        val monitor = DiagnosticMonitor()
        val context = BoundedContextBuilder.assumingTests()
            .add(repository)
            .addEventDispatcher(monitor)
            .build()
        context.use {
            val event = GivenEvent.arbitrary()
            val envelope = EventEnvelope.of(event)
            val endpoint = ProjectionEndpoint.of<String, SavingProjection, SavedString>(
                repository,
                envelope
            )

            val outcome = endpoint.dispatchTo(projection.id)

            outcome.hasIgnored() shouldBe true
            outcome.propagatedSignal shouldBe envelope.messageId()
            monitor.handlerFailureEvents().shouldBeEmpty()
        }
    }

    @Test
    fun `expose 'play events' operation to package`() {
        val stringImported = stringImported { value = "eins zwei drei" }
        val integerImported = int32Imported { value = 123 }
        val nextVersion = Versions.increment(projection.version())
        val e1 = eventFactory.createEvent(stringImported, nextVersion)
        val e2 = eventFactory.createEvent(integerImported, Versions.increment(nextVersion))

        val projectionChanged = Projection.playOn(projection, ImmutableList.of(e1, e2))
        projectionChanged shouldBe true

        val projectionState = projection.state().value
        projectionState shouldContain stringImported.value
        projectionState shouldContain integerImported.value.toString()
    }

    @Test
    fun `not dispatch event if it does not match filters`() {
        val projection = Given.projectionOfClass(NoDefaultOptionProjection::class.java)
            .withId(newUuid())
            .build()
        val skipped = stringImported { value = "BBB" }
        dispatch(projection, eventFactory.createEvent(skipped))
        assertThat(projection.state())
            // Ignore the difference in the ID field of the state that
            // was set automatically by the tx.
            .comparingExpectedFieldsOnly()
            .isEqualTo(SavedString.getDefaultInstance())

        val dispatched = stringImported { value = ACCEPTED_VALUE }
        dispatch(projection, eventFactory.createEvent(dispatched))
        projection.state().value shouldBe ACCEPTED_VALUE
    }

    private fun newId(): ProjectId = projectId { id = newUuid() }
}
