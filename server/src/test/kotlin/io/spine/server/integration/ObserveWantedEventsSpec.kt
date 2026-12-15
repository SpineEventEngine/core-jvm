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

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.spine.core.BoundedContextName
import io.spine.core.BoundedContextNames.newName
import io.spine.server.Application
import io.spine.server.application
import io.spine.server.event.EventBus
import io.spine.server.given.context
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.server.type.EventClass
import io.spine.test.integration.event.ItgProjectCreated
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks that a context publishes the events that other contexts want, whether they write
 * the type of an event as a type name, or as a type URL with any prefix.
 */
@DisplayName("`ObserveWantedEvents` should")
internal class ObserveWantedEventsSpec {

    private lateinit var app: Application
    private lateinit var bus: EventBus
    private lateinit var observer: ObserveWantedEvents

    @BeforeEach
    fun createObserver() {
        app = application {
            serverEnvironment = serverEnvironment {}
            add(singleTenantContext(PUBLISHING) {})
        }
        val context = app.context(PUBLISHING)
        bus = context.eventBus()
        val adapter = BusAdapter(context.internalAccess().broker(), bus)
        observer = ObserveWantedEvents(context.name(), adapter)
        withClue("A new context must not publish the event.") {
            bus.registeredEventClasses() shouldNotContain wantedEvent
        }
    }

    @AfterEach
    fun closeApplication() {
        app.close()
    }

    @ParameterizedTest(name = "publish the events requested as `{0}`")
    @ValueSource(strings = [NAME, URL, EARLIER_URL])
    fun `publish the requested events, whatever the form of their type is`(type: String) {
        observer.receive(reader, type)

        bus.registeredEventClasses() shouldContain wantedEvent
    }

    @Test
    fun `keep publishing the events if a context requests them again in another form`() {
        observer.receive(reader, EARLIER_URL)
        observer.receive(reader, NAME)

        bus.registeredEventClasses() shouldContain wantedEvent
    }

    @Test
    fun `publish the events until no context wants them, whatever the forms of the requests`() {
        observer.receive(reader, EARLIER_URL)
        observer.receive(otherReader, NAME)

        observer.receive(reader)
        bus.registeredEventClasses() shouldContain wantedEvent

        observer.receive(otherReader)
        bus.registeredEventClasses() shouldNotContain wantedEvent
    }

    private companion object {

        const val PUBLISHING = "ObserveWantedEventsSpec.Publishing"

        /**
         * The name of the type of the wanted event.
         */
        const val NAME = "spine.test.integration.event.ItgProjectCreated"

        /**
         * The type URL of the event with the current prefix.
         */
        const val URL = "p/$NAME"

        /**
         * The type URL of the event, as earlier versions of the framework wrote it.
         */
        const val EARLIER_URL = "type.spine.io/$NAME"

        val wantedEvent: EventClass = EventClass.from(ItgProjectCreated::class.java)

        val reader: BoundedContextName = newName("ObserveWantedEventsSpec.Reader")
        val otherReader: BoundedContextName = newName("ObserveWantedEventsSpec.OtherReader")

        /**
         * Passes to this observer the request of the given context for the events of
         * the given types only.
         */
        fun ObserveWantedEvents.receive(from: BoundedContextName, vararg types: String) {
            val request = externalEventsWanted {
                type.addAll(types.map { externalEventType { typeName = it } })
            }
            onNext(ExternalMessages.of(request, from))
        }
    }
}
