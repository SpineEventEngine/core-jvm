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

package io.spine.testing.server.blackbox

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.server.type.CommandEnvelope
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.blackbox.given.Given.createProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`BlackBoxSetup` should")
internal class BlackBoxSetupSpec {

    private val requestFactory = TestActorRequestFactory(BlackBoxSetupSpec::class.java)

    @Test
    fun `wrap a command message into a 'Command'`() {
        val message = createProject()

        val command = BlackBoxSetup.command(message, requestFactory)

        CommandEnvelope.of(command).message() shouldBe message
    }

    @Test
    fun `return an already built 'Command' as-is`() {
        val message = createProject()
        val prebuilt = requestFactory.command().create(message)

        val command = BlackBoxSetup.command(prebuilt, requestFactory)

        command shouldBeSameInstanceAs prebuilt
    }
}
