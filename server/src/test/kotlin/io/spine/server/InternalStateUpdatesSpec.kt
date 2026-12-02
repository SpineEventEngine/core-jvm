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

import com.google.protobuf.Empty
import com.google.protobuf.Message
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.base.EntityState
import io.spine.base.EventMessage
import io.spine.base.Identifier.newUuid
import io.spine.base.Time.currentTime
import io.spine.core.EventId
import io.spine.core.MessageId
import io.spine.core.Subscribe
import io.spine.core.UserId
import io.spine.core.messageId
import io.spine.protobuf.AnyPacker.pack
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.bc.given.SecretProjectRepository
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.model.InsufficientVisibilityError
import io.spine.server.given.DispatcherProbe
import io.spine.server.given.context
import io.spine.server.given.organizations.Organization
import io.spine.server.given.organizations.OrganizationId
import io.spine.server.given.organizations.organization
import io.spine.server.projection.Projection
import io.spine.server.projection.ProjectionRepository
import io.spine.server.route.StateUpdateRouting
import io.spine.system.server.SystemBoundedContexts.systemOf
import io.spine.system.server.event.EntityArchived
import io.spine.system.server.event.EntityDeleted
import io.spine.system.server.event.EntityRestored
import io.spine.system.server.event.EntityStateChanged
import io.spine.system.server.event.EntityUnarchived
import io.spine.system.server.event.EventDispatchedToSubscriber
import io.spine.system.server.event.entityArchived
import io.spine.system.server.event.entityDeleted
import io.spine.system.server.event.entityRestored
import io.spine.system.server.event.entityStateChanged
import io.spine.system.server.event.entityUnarchived
import io.spine.test.bc.ProjectId
import io.spine.test.bc.ProjectView
import io.spine.test.bc.SecretProject
import io.spine.test.bc.projectId
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import io.spine.type.TypeUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks that the updates of an internal entity state reach only the receptors of
 * the Bounded Context that serves the entity.
 *
 * [SecretProject] is marked with `(internal_type)`, and [Organization] is not internal.
 */
@DisplayName("The updates of an internal entity state should")
internal class InternalStateUpdatesSpec {

    private val events = TestEventFactory.newInstance(TestActorRequestFactory(javaClass))

    /**
     * The application built by the current test, closed after it.
     */
    private lateinit var app: Application

    @AfterEach
    fun closeApplication() {
        if (::app.isInitialized) {
            app.close()
        }
    }

    @Test
    fun `reach a subscriber of the context that serves the entity`() {
        val subscriber = SecretProjectSubscriber()
        app = newApplication(
            singleTenantContext(SERVING) {
                add(SecretProjectRepository())
                addEventDispatcher(subscriber)
            }
        )
        val project = newSecretProject()

        postUpdate(project, app.context(SERVING))

        subscriber.projects shouldContainExactly listOf(project)
    }

    @Test
    fun `fail the build of another context whose receptor subscribes to them`() {
        shouldThrow<InsufficientVisibilityError> {
            app = newApplication(
                singleTenantContext(SUBSCRIBING) {
                    addEventDispatcher(SecretProjectSubscriber())
                },
                singleTenantContext(SERVING) { add(SecretProjectRepository()) }
            )
        }
    }

    @Test
    fun `reach a subscriber of the serving context, even if it is added before the repository`() {
        val subscriber = SecretProjectSubscriber()
        app = newApplication(
            singleTenantContext(SERVING) {
                addEventDispatcher(subscriber)
                add(SecretProjectRepository())
            }
        )
        val project = newSecretProject()

        postUpdate(project, app.context(SERVING))

        subscriber.projects shouldContainExactly listOf(project)
    }

    @Test
    fun `fail the build of another context whose projection subscribes to them`() {
        shouldThrow<InsufficientVisibilityError> {
            app = newApplication(
                singleTenantContext(SUBSCRIBING) { add(NameViewRepository()) },
                singleTenantContext(SERVING) { add(SecretProjectRepository()) }
            )
        }
    }

    @Test
    fun `be subscribed to by a projection of the serving context added before the repository`() {
        shouldNotThrowAny {
            app = newApplication(
                singleTenantContext(SERVING) {
                    add(NameViewRepository())
                    add(SecretProjectRepository())
                }
            )
        }
    }

    @Test
    fun `fail the installation of a probe in another context, leaving nothing of the probe`() {
        app = newApplication(
            singleTenantContext(SUBSCRIBING) {},
            singleTenantContext(SERVING) { add(SecretProjectRepository()) }
        )
        val subscribing = app.context(SUBSCRIBING)
        val watcher = UpdateWatcher()
        // The watcher comes first, so it would be registered before the subscriber fails.
        val probe = DispatcherProbe(watcher, SecretProjectSubscriber())

        shouldThrow<InsufficientVisibilityError> {
            subscribing.install(probe)
        }
        postUpdate(newOrganization(), subscribing)

        assertSoftly {
            subscribing.hasProbe() shouldBe false
            probe.isRegistered() shouldBe false
            subscribing.commandBus().hasListener(probe.commandListener()) shouldBe false
            subscribing.eventBus().hasListener(probe.eventListener()) shouldBe false
            watcher.states.shouldBeEmpty()
        }
    }

    @Test
    fun `not reach a receptor of all the updates in another context`() {
        val watcher = UpdateWatcher()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(watcher) },
            singleTenantContext(SERVING) { add(SecretProjectRepository()) }
        )
        val organization = newOrganization()

        postUpdate(newSecretProject(), app.context(SERVING))
        postUpdate(organization, app.context(SERVING))

        watcher.states shouldContainExactly listOf(organization)
    }

    @Test
    fun `not reach another context inside the report of their dispatching to a projection`() {
        val watcher = DispatchWatcher()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(watcher) },
            singleTenantContext(SERVING) {
                add(SecretProjectRepository())
                add(NameViewRepository())
            }
        )
        val organization = newOrganization()

        postUpdate(newSecretProject(), app.context(SERVING))
        postUpdate(organization, app.context(SERVING))

        watcher.states shouldContainExactly listOf(organization)
    }

    @Test
    fun `not reach another context inside the other lifecycle events that carry them`() {
        val watcher = LifecycleWatcher()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(watcher) },
            singleTenantContext(SERVING) { add(SecretProjectRepository()) }
        )
        val organization = newOrganization()

        postLifecycleEvents(newSecretProject(), app.context(SERVING))
        postLifecycleEvents(organization, app.context(SERVING))

        watcher.states shouldContainExactly List(LIFECYCLE_EVENTS) { organization }
    }

    private fun newApplication(vararg builders: BoundedContextBuilder): Application =
        application {
            serverEnvironment = serverEnvironment {}
            builders.forEach { add(it) }
        }

    /**
     * Posts an update of the given state to the System context of the given context,
     * as the context does when it serves the entity.
     */
    private fun postUpdate(state: EntityState<*>, context: BoundedContext) {
        val update = entityStateChanged {
            entity = entityOf(state)
            when_ = currentTime()
            oldState = pack(state.defaultInstanceForType)
            newState = pack(state)
            signalId += SIGNAL_ID
        }
        post(update, context)
    }

    /**
     * Posts to the System context of the given context the lifecycle events, other than
     * the state update, that carry the given state: the entity is archived, deleted,
     * unarchived, and restored.
     */
    private fun postLifecycleEvents(entityState: EntityState<*>, context: BoundedContext) {
        val id = entityOf(entityState)
        val packed = pack(entityState)
        val lifecycleEvents = listOf(
            entityArchived {
                entity = id
                signalId += SIGNAL_ID
                lastState = packed
            },
            entityDeleted {
                entity = id
                signalId += SIGNAL_ID
                markedAsDeleted = true
                lastState = packed
            },
            entityUnarchived {
                entity = id
                signalId += SIGNAL_ID
                state = packed
            },
            entityRestored {
                entity = id
                signalId += SIGNAL_ID
                state = packed
            }
        )
        lifecycleEvents.forEach { post(it, context) }
    }

    private fun post(systemEvent: EventMessage, context: BoundedContext) {
        systemOf(context).eventBus().post(events.createEvent(systemEvent))
    }

    private companion object {

        const val SUBSCRIBING = "InternalStateUpdatesSubscribing"
        const val SERVING = "InternalStateUpdatesServing"

        /**
         * The number of the lifecycle events posted by [postLifecycleEvents].
         */
        const val LIFECYCLE_EVENTS = 4

        /**
         * The ID of the signal that caused the posted system events.
         */
        val SIGNAL_ID: MessageId = messageId {
            id = pack(EventId.getDefaultInstance())
            typeUrl = "example.org/test.Event"
        }

        /**
         * Returns the ID of the entity with the given state, as system events carry it.
         */
        fun entityOf(state: EntityState<*>): MessageId = messageId {
            id = pack(Empty.getDefaultInstance())
            typeUrl = TypeUrl.of(state).value()
        }

        fun newSecretProject(): SecretProject =
            SecretProject.newBuilder()
                .setId(newUuid())
                .setName("Skunk Works")
                .build()

        fun newOrganization(): Organization =
            organization {
                id = OrganizationId.generate()
                name = "Developers"
                head = UserId.getDefaultInstance()
                member += UserId.getDefaultInstance()
            }
    }

    /**
     * Remembers the states of the secret projects it receives.
     */
    private class SecretProjectSubscriber : AbstractSubscriber() {

        private val received = mutableListOf<SecretProject>()

        /**
         * The received states, in the order of receiving.
         */
        val projects: List<SecretProject>
            get() = received.toList()

        @Subscribe
        internal fun on(project: SecretProject) {
            received.add(project)
        }
    }

    /**
     * Remembers the new states of all the updates it receives.
     */
    private class UpdateWatcher : AbstractSubscriber() {

        private val received = mutableListOf<Message>()

        /**
         * The received states, in the order of receiving.
         */
        val states: List<Message>
            get() = received.toList()

        @Subscribe
        internal fun on(update: EntityStateChanged) {
            received.add(unpack(update.newState))
        }
    }

    /**
     * Shows the name of a secret project or of an organization.
     *
     * Its lifecycle reports each update dispatched to it with `EventDispatchedToSubscriber`,
     * which carries the update.
     */
    internal class NameView : Projection<ProjectId, ProjectView, ProjectView.Builder>() {

        @Subscribe
        internal fun on(project: SecretProject) = alter { name = project.name }

        @Subscribe
        internal fun on(organization: Organization) = alter { name = organization.name }
    }

    /**
     * Routes the updates of secret projects and of organizations to [NameView]s.
     */
    internal class NameViewRepository : ProjectionRepository<ProjectId, NameView, ProjectView>() {

        override fun setupStateRouting(routing: StateUpdateRouting<ProjectId>) {
            routing
                .route<SecretProject> { project -> setOf(projectId { id = project.id }) }
                .route<Organization> { organization -> setOf(projectId { id = organization.name }) }
        }
    }

    /**
     * Remembers the new states of the updates whose dispatching to a subscriber
     * is reported to it.
     */
    private class DispatchWatcher : AbstractSubscriber() {

        private val received = mutableListOf<Message>()

        /**
         * The new states of the reported updates, in the order of receiving.
         */
        val states: List<Message>
            get() = received.toList()

        @Subscribe
        internal fun on(dispatched: EventDispatchedToSubscriber) {
            val update = dispatched.payload.enclosedMessage()
            if (update is EntityStateChanged) {
                received.add(unpack(update.newState))
            }
        }
    }

    /**
     * Remembers the states carried by the lifecycle events it receives, other than
     * the state updates.
     */
    private class LifecycleWatcher : AbstractSubscriber() {

        private val received = mutableListOf<Message>()

        /**
         * The carried states, in the order of receiving.
         */
        val states: List<Message>
            get() = received.toList()

        @Subscribe
        internal fun on(event: EntityArchived) {
            received.add(unpack(event.lastState))
        }

        @Subscribe
        internal fun on(event: EntityDeleted) {
            received.add(unpack(event.lastState))
        }

        @Subscribe
        internal fun on(event: EntityUnarchived) {
            received.add(unpack(event.state))
        }

        @Subscribe
        internal fun on(event: EntityRestored) {
            received.add(unpack(event.state))
        }
    }
}
