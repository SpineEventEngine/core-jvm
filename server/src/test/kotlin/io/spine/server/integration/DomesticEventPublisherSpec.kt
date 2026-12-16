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

package io.spine.server.integration

import com.google.protobuf.Empty
import com.google.protobuf.copy
import io.kotest.matchers.shouldBe
import io.spine.base.Time.currentTime
import io.spine.core.Event
import io.spine.core.EventId
import io.spine.core.MessageId
import io.spine.core.copy
import io.spine.core.messageId
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.given.organizations.Organization
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.system.server.entityTypeName
import io.spine.system.server.event.EntityStateChanged
import io.spine.system.server.event.EventDispatchedToSubscriber
import io.spine.system.server.event.entityStateChanged
import io.spine.system.server.event.eventDispatchedToSubscriber
import io.spine.test.bc.SecretProject
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks which reports of dispatching an event to a subscriber `DomesticEventPublisher`
 * passes to other contexts.
 *
 * [SecretProject] is marked with `(internal_type)`, and [Organization] is not internal.
 */
@DisplayName("`DomesticEventPublisher` should")
internal class DomesticEventPublisherSpec {

    private val events = TestEventFactory.newInstance(TestActorRequestFactory(javaClass))

    private val publisher = DomesticEventPublisher(
        IntegrationBroker(),
        EventClass.from(EventDispatchedToSubscriber::class.java)
    )

    @Test
    fun `not publish the report of dispatching a report that carries an internal update`() {
        val update = events.createEvent(updateOf(TypeName.of(SecretProject::class.java)))
        val report = events.createEvent(reportOf(update))
        val reportOfReport = events.createEvent(reportOf(report))

        publisher.canDispatch(EventEnvelope.of(reportOfReport)) shouldBe false
    }

    @Test
    fun `publish the report of dispatching a report that carries a non-internal update`() {
        val update = events.createEvent(updateOf(TypeName.of(Organization::class.java)))
        val report = events.createEvent(reportOf(update))
        val reportOfReport = events.createEvent(reportOf(report))

        publisher.canDispatch(EventEnvelope.of(reportOfReport)) shouldBe true
    }

    @Test
    fun `publish the report of dispatching a report received from another context`() {
        // The update is of an entity of the other context, so its state type is unknown here.
        // Only the received report is marked as external, not the update it carries.
        val update = events.createEvent(updateOf(UNKNOWN_STATE_TYPE))
        val received = events.createEvent(reportOf(update)).fromAnotherContext()
        val reportOfReceived = events.createEvent(reportOf(received))

        publisher.canDispatch(EventEnvelope.of(reportOfReceived)) shouldBe true
    }

    @Test
    fun `publish the report of dispatching a received report of an event unknown here`() {
        // The other context reports dispatching an event of its own, whose type is unknown here.
        val event = events.createEvent(updateOf(TypeName.of(Organization::class.java)))
        // Building an event validates its message, which needs the type to be known.
        val foreign = event.toBuilder()
            .setMessage(event.message.toBuilder().setTypeUrl(UNKNOWN_EVENT_URL))
            .buildPartial()
        val received = events.createEvent(reportOf(foreign)).fromAnotherContext()
        val reportOfReceived = events.createEvent(reportOf(received))

        publisher.canDispatch(EventEnvelope.of(reportOfReceived)) shouldBe true
    }

    private companion object {

        /**
         * The name of a state type unknown to this context.
         */
        val UNKNOWN_STATE_TYPE: TypeName = TypeName.of("example.Unknown")

        /**
         * The type URL of a packed event of a type unknown to this context.
         */
        const val UNKNOWN_EVENT_URL = "example.org/example.UnknownEvent"

        /**
         * The ID of a message whose type does not matter for the checks.
         */
        val SOME_MESSAGE: MessageId = messageId {
            id = pack(EventId.getDefaultInstance())
            typeName = "example.Message"
        }

        /**
         * Creates an update of an entity whose state is of the given type.
         */
        fun updateOf(stateType: TypeName): EntityStateChanged = entityStateChanged {
            entity = messageId {
                id = pack(Empty.getDefaultInstance())
                typeName = stateType.value()
            }
            // The default state of the given type.
            newState = pack(Empty.getDefaultInstance()).copy {
                typeUrl = "example.org/${stateType.value()}"
            }
            signalId += SOME_MESSAGE
        }

        /**
         * Creates the report of dispatching the given event to a subscriber.
         */
        fun reportOf(dispatched: Event): EventDispatchedToSubscriber =
            eventDispatchedToSubscriber {
                receiver = SOME_MESSAGE
                payload = dispatched
                whenDispatched = currentTime()
                entityType = entityTypeName { javaClassName = "example.Subscriber" }
            }

        /**
         * Returns a copy of this event as it is received from another context.
         */
        fun Event.fromAnotherContext(): Event =
            copy { context = context.copy { external = true } }
    }
}
