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
import io.kotest.matchers.shouldBe
import io.spine.server.Application
import io.spine.server.application
import io.spine.server.entity.model.StateClass
import io.spine.server.given.context
import io.spine.server.given.organizations.Organization
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.test.bc.SecretProject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * [SecretProject] is `INTERNAL`, and [Organization] is `PUBLIC`.
 */
@DisplayName("`BusAdapter` should")
internal class BusAdapterSpec {

    private lateinit var app: Application

    @BeforeEach
    fun createApplication() {
        app = application {
            serverEnvironment = serverEnvironment {}
            add(singleTenantContext(CONTEXT) {})
        }
    }

    @AfterEach
    fun closeApplication() {
        app.close()
    }

    @Test
    fun `publish no updates of an 'INTERNAL' state that another context asks for`() {
        val context = app.context(CONTEXT)
        val bus = context.eventBus()
        val adapter = BusAdapter(context.internalAccess().broker(), bus)
        val before = bus.registeredEventClasses()
        withClue("A new context must have no dispatcher of entity state updates.") {
            before shouldNotContain StateClass.updateEvent()
        }

        adapter.register(SecretProject::class.java)
        bus.registeredEventClasses() shouldBe before

        adapter.register(Organization::class.java)
        bus.registeredEventClasses() shouldContain StateClass.updateEvent()
    }

    private companion object {
        const val CONTEXT = "BusAdapterSpec"
    }
}
