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
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.spine.base.EntityState
import io.spine.base.Time.currentTime
import io.spine.environment.Tests
import io.spine.core.EventId
import io.spine.core.MessageId
import io.spine.core.Subscribe
import io.spine.core.UserId
import io.spine.core.messageId
import io.spine.protobuf.AnyPacker.pack
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.bus.Listener
import io.spine.server.event.AbstractSubscriber
import io.spine.server.given.DispatcherProbe
import io.spine.server.given.RecordingTransport
import io.spine.server.given.context
import io.spine.server.given.groups.Group
import io.spine.server.given.groups.GroupId
import io.spine.server.given.groups.group
import io.spine.server.given.organizations.Organization
import io.spine.server.given.organizations.OrganizationId
import io.spine.server.given.organizations.organization
import io.spine.server.transport.TransportFactory
import io.spine.server.type.EventEnvelope
import io.spine.system.server.SystemBoundedContexts.systemOf
import io.spine.system.server.event.EntityStateChanged
import io.spine.system.server.event.entityStateChanged
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks that a subscriber to an entity state takes the updates of the state from
 * the Bounded Context that serves the entity, whichever context it is.
 *
 * The packages of the subscribers and of the state types used here carry no Bounded Context
 * annotations, so the checks also show that the updates do not depend on them.
 */
@DisplayName("A subscriber to an entity state should take its updates")
internal class StateUpdatesOfEveryContextSpec {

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
    fun `from its own context, once, with nothing published through the broker`() {
        val subscriber = OrganizationSubscriber()
        val transport = RecordingTransport()
        app = newApplication(
            transport,
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(SERVING) {}
        )
        val organization = newOrganization()

        postUpdate(organization, app.context(SUBSCRIBING))

        subscriber.organizations shouldContainExactly listOf(organization)
        transport.publishedUpdates().shouldBeEmpty()
    }

    @Test
    fun `from another context, published through the broker once`() {
        val subscriber = OrganizationSubscriber()
        val transport = RecordingTransport()
        app = newApplication(
            transport,
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(SERVING) {}
        )
        val organization = newOrganization()

        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
        transport.publishedUpdates() shouldContainExactly listOf(stateType)
    }

    @Test
    fun `from another context, once for each of the contexts that subscribe to the state`() {
        val subscriber = OrganizationSubscriber()
        val otherSubscriber = OrganizationSubscriber()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(OTHER_SUBSCRIBING) { addEventDispatcher(otherSubscriber) },
            singleTenantContext(SERVING) {}
        )
        val organization = newOrganization()

        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
        otherSubscriber.organizations shouldContainExactly listOf(organization)
    }

    @Test
    fun `from another context, which passes on only the updates of the subscribed states`() {
        val subscriber = OrganizationSubscriber()
        val arrived = mutableListOf<String>()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) {
                addEventDispatcher(subscriber)
                addEventListener(Listener { event -> externalUpdateType(event)?.let(arrived::add) })
            },
            singleTenantContext(SERVING) {}
        )
        val organization = newOrganization()

        postUpdate(newGroup(), app.context(SERVING))
        postUpdate(organization, app.context(SERVING))

        arrived shouldContainExactly listOf(stateType)
        subscriber.organizations shouldContainExactly listOf(organization)
    }

    @Test
    fun `from another context, after another subscriber to the state is removed`() {
        val subscriber = OrganizationSubscriber()
        val probed = OrganizationSubscriber()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(SERVING) {}
        )
        val subscribing = app.context(SUBSCRIBING)
        subscribing.install(DispatcherProbe(probed))
        subscribing.removeProbe()
        val organization = newOrganization()

        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
        probed.organizations.shouldBeEmpty()
    }

    @Test
    fun `from its own context only, if the subscriber takes no events of other contexts`() {
        val local = OrganizationSubscriber(takesEventsOfOtherContexts = false)
        val regular = OrganizationSubscriber()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) {
                addEventDispatcher(local)
                addEventDispatcher(regular)
            },
            singleTenantContext(SERVING) {}
        )
        val own = newOrganization()
        val remote = newOrganization()

        postUpdate(own, app.context(SUBSCRIBING))
        postUpdate(remote, app.context(SERVING))

        local.organizations shouldContainExactly listOf(own)
        regular.organizations shouldContainExactlyInAnyOrder listOf(own, remote)
    }

    @Test
    fun `from every context, if it takes the update events, published through the broker once`() {
        val watcher = UpdateWatcher()
        val transport = RecordingTransport()
        app = newApplication(
            transport,
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(watcher) },
            singleTenantContext(SERVING) {}
        )
        val group = newGroup()
        val organization = newOrganization()

        postUpdate(group, app.context(SUBSCRIBING))
        postUpdate(organization, app.context(SERVING))

        watcher.states shouldContainExactlyInAnyOrder listOf(group, organization)
        transport.publishedUpdates() shouldContainExactly listOf(updateEventType)
    }

    @Test
    fun `from another context, once, beside a receptor of all the updates`() {
        val subscriber = OrganizationSubscriber()
        val watcher = UpdateWatcher()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) {
                addEventDispatcher(subscriber)
                addEventDispatcher(watcher)
            },
            singleTenantContext(SERVING) {}
        )
        val organization = newOrganization()

        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
        watcher.states shouldContainExactly listOf(organization)
    }

    @Test
    fun `from another context, after a receptor of all the updates is removed`() {
        val subscriber = OrganizationSubscriber()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(SERVING) {}
        )
        val subscribing = app.context(SUBSCRIBING)
        subscribing.install(DispatcherProbe(UpdateWatcher()))
        subscribing.removeProbe()
        val organization = newOrganization()

        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
    }

    @Test
    fun `of the subscribed states only, if the class also takes the update events themselves`() {
        val subscriber = MixedSubscriber()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) { addEventDispatcher(subscriber) },
            singleTenantContext(SERVING) {}
        )
        val ownGroup = newGroup()
        val organization = newOrganization()

        postUpdate(ownGroup, app.context(SUBSCRIBING))
        postUpdate(newGroup(), app.context(SERVING))
        postUpdate(organization, app.context(SERVING))

        subscriber.organizations shouldContainExactly listOf(organization)
        subscriber.otherStates shouldContainExactly listOf(ownGroup)
    }

    @Test
    fun `of the subscribed states only, even beside a receptor of all the updates`() {
        val subscriber = MixedSubscriber()
        val watcher = UpdateWatcher()
        app = newApplication(
            singleTenantContext(SUBSCRIBING) {
                addEventDispatcher(subscriber)
                addEventDispatcher(watcher)
            },
            singleTenantContext(SERVING) {}
        )
        val ownGroup = newGroup()
        val foreignGroup = newGroup()
        val organization = newOrganization()

        postUpdate(ownGroup, app.context(SUBSCRIBING))
        postUpdate(foreignGroup, app.context(SERVING))
        postUpdate(organization, app.context(SERVING))

        watcher.states shouldContainExactlyInAnyOrder listOf(ownGroup, foreignGroup, organization)
        subscriber.organizations shouldContainExactly listOf(organization)
        subscriber.otherStates shouldContainExactly listOf(ownGroup)
    }

    private fun newApplication(vararg builders: BoundedContextBuilder): Application =
        application {
            serverEnvironment = serverEnvironment {}
            builders.forEach { add(it) }
        }

    private fun newApplication(
        transport: TransportFactory,
        vararg builders: BoundedContextBuilder
    ): Application =
        application {
            serverEnvironment = serverEnvironment {
                under<Tests> { use(transport) }
            }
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
            signalId += someEvent()
        }
        systemOf(context).eventBus().post(events.createEvent(update))
    }

    private companion object {

        const val SUBSCRIBING = "StateUpdatesOfEveryContextSubscribing"
        const val OTHER_SUBSCRIBING = "StateUpdatesOfEveryContextOtherSubscribing"
        const val SERVING = "StateUpdatesOfEveryContextServing"

        /**
         * The name of the type of the state whose updates the tests post.
         */
        val stateType: String = TypeName.of(Organization::class.java).value()

        /**
         * The name of the type of the events that report the updates.
         */
        val updateEventType: String = TypeName.of(EntityStateChanged::class.java).value()

        /**
         * The target types of the channels that may carry the updates of organizations.
         */
        val updateChannels = setOf(stateType, updateEventType)

        /**
         * Obtains the target types of the messages published through the channels that may carry
         * the updates of organizations, one for each message.
         */
        fun RecordingTransport.publishedUpdates(): List<String> =
            publishedTypes.filter { it in updateChannels }

        fun newOrganization(): Organization =
            organization {
                id = OrganizationId.generate()
                name = "Developers"
                head = UserId.getDefaultInstance()
                member += UserId.getDefaultInstance()
            }

        fun newGroup(): Group =
            group {
                id = GroupId.generate()
                name = "Admins"
                participant += UserId.getDefaultInstance()
            }

        /**
         * Creates the ID of an entity with the given state.
         */
        fun entityOf(state: EntityState<*>): MessageId =
            messageId {
                id = pack(Empty.getDefaultInstance())
                typeName = TypeName.of(state).value()
            }

        /**
         * Creates the ID of an event that caused an update.
         */
        fun someEvent(): MessageId =
            messageId {
                id = pack(EventId.getDefaultInstance())
                typeName = "test.Event"
            }

        /**
         * Obtains the type name of the entity state if the given event is an update of a state
         * that came from another context.
         */
        fun externalUpdateType(event: EventEnvelope): String? {
            val message = event.message()
            return if (event.isExternal && message is EntityStateChanged) {
                message.entity.typeName
            } else {
                null
            }
        }
    }

    /**
     * Remembers the states of the organizations it receives.
     */
    private class OrganizationSubscriber(
        private val takesEventsOfOtherContexts: Boolean = true
    ) : AbstractSubscriber() {

        private val received = mutableListOf<Organization>()

        /**
         * The received states, in the order of receiving.
         */
        val organizations: List<Organization>
            get() = received.toList()

        override fun takesEventsOfOtherContexts(): Boolean = takesEventsOfOtherContexts

        @Subscribe
        internal fun on(organization: Organization) {
            received.add(organization)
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
     * Subscribes to the states of the organizations, and takes the other updates
     * as events.
     */
    private class MixedSubscriber : AbstractSubscriber() {

        private val receivedOrganizations = mutableListOf<Organization>()
        private val receivedOther = mutableListOf<Message>()

        /**
         * The received states of the organizations, in the order of receiving.
         */
        val organizations: List<Organization>
            get() = receivedOrganizations.toList()

        /**
         * The new states of the other received updates, in the order of receiving.
         */
        val otherStates: List<Message>
            get() = receivedOther.toList()

        @Subscribe
        internal fun on(organization: Organization) {
            receivedOrganizations.add(organization)
        }

        @Subscribe
        internal fun on(update: EntityStateChanged) {
            receivedOther.add(unpack(update.newState))
        }
    }
}
