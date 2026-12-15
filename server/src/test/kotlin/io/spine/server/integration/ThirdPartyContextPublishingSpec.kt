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

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotContainAnyOf
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.spine.core.BoundedContextNames.newName
import io.spine.core.Event
import io.spine.environment.Tests
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.Application
import io.spine.server.application
import io.spine.server.given.RecordingStorageFactory
import io.spine.server.given.RecordingTransport
import io.spine.server.integration.given.DocumentRepository
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.testing.core.given.GivenUserId
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks that a [ThirdPartyContext] builds nothing of a Bounded Context, and only publishes
 * the events it emits.
 */
@DisplayName("`ThirdPartyContext`, as a publisher of events, should")
internal class ThirdPartyContextPublishingSpec {

    private val transport = RecordingTransport()
    private val storage = RecordingStorageFactory()
    private val documents = DocumentRepository()
    private val imports = ThirdPartyContext.singleTenant(IMPORTS)

    private val application: Application = application {
        serverEnvironment = serverEnvironment {
            under<Tests> {
                use(transport)
                use(storage)
            }
        }
        add(singleTenantContext(DOCUMENTS) { add(documents) })
        add(imports)
    }

    @AfterEach
    fun closeApplication() {
        application.close()
    }

    @Test
    fun `create no storage`() {
        storage.contexts shouldContain documentsName
        storage.contexts shouldNotContainAnyOf listOf(importsName, importsName.toSystem())
    }

    @Test
    fun `send no messages when its application is built`() {
        transport.published.map { it.origin } shouldContain documentsName
        transport.published.map { it.origin } shouldNotContainAnyOf
                listOf(importsName, importsName.toSystem())
    }

    @Test
    fun `publish each event it emits to the channel of the event type, under its name`() {
        val event = openOfficeDocumentUploaded {
            id = DocumentId.generate()
            text = "A document of a third-party system"
        }

        imports.emittedEvent(event, GivenUserId.newUuid())

        val published = transport.published.filter { it.origin == importsName }
        published.map { it.channelType } shouldContainExactly listOf(TypeName.of(event).value())
        val emitted = unpack(published.single().message.originalMessage, Event::class.java)
        emitted.enclosedMessage() shouldBe event
        emitted.context().producer() shouldBe importsName
        documents.find(event.id).shouldBePresent()
    }

    private companion object {

        const val IMPORTS = "ThirdPartyContextPublishingSpec.Imports"
        const val DOCUMENTS = "ThirdPartyContextPublishingSpec.Documents"

        val importsName = newName(IMPORTS)
        val documentsName = newName(DOCUMENTS)
    }
}
