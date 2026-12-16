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

import io.kotest.inspectors.forAll
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.spine.core.Subscribe
import io.spine.environment.Tests
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.Application
import io.spine.server.application
import io.spine.server.event.AbstractSubscriber
import io.spine.server.given.RecordingTransport
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.test.integration.event.ItgProjectCreated
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks the form of the types that a context writes into the messages and the channels
 * of the transport.
 */
@DisplayName("`IntegrationBroker` should")
internal class IntegrationBrokerSpec {

    private val transport = RecordingTransport()

    private val application: Application = application {
        serverEnvironment = serverEnvironment {
            under<Tests> { use(transport) }
        }
        add(singleTenantContext("IntegrationBrokerSpec") {
            addEventDispatcher(ProjectCreationSubscriber())
        })
    }

    @AfterEach
    fun closeApplication() {
        application.close()
    }

    @Test
    fun `request the wanted events by the plain names of their types`() {
        val requested = transport.published
            .filter { it.channelType == REQUESTS }
            .map { unpack(it.message.originalMessage, ExternalEventsWanted::class.java) }
            .flatMap { it.typeList }
            .map { it.typeName }

        requested shouldContain "spine.test.integration.event.ItgProjectCreated"
        requested.forAll { it shouldNotContain "/" }
    }

    @Test
    fun `name its service channels after the plain names of the message types`() {
        transport.publishedTypes.toSet() shouldBe
                setOf(REQUESTS, "spine.server.integration.BoundedContextOnline")
    }

    /**
     * Makes its context want the events of one type.
     */
    private class ProjectCreationSubscriber : AbstractSubscriber() {

        @Subscribe
        internal fun on(@Suppress("UNUSED_PARAMETER") event: ItgProjectCreated) = Unit
    }

    private companion object {

        /**
         * The target type of the channel of the requests for events.
         */
        const val REQUESTS = "spine.server.integration.ExternalEventsWanted"
    }
}
