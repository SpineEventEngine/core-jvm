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

package io.spine.client

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.Ack
import io.spine.core.Responses.statusOk
import io.spine.test.client.ClProjectCreated
import io.spine.test.commands.cmdCreateProject
import io.spine.testing.logging.mute.MuteLogging
import io.spine.validation.NonValidated
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout as TestTimeout

@MuteLogging
@DisplayName("The activation timeout of a client should")
internal class ActivationTimeoutSpec {

    /**
     * The test fails if the client waits for the default time, which is 10 seconds.
     */
    @Test
    @TestTimeout(5)
    fun `limit the wait for the confirmation of the server`() {
        val errors = CopyOnWriteArrayList<Throwable>()
        StubSubscriptionServer(
            commandAck = okAck(),
            confirmsActivation = false,
            configureClient = {
                activationTimeout(50, MILLISECONDS)
                onStreamingError { errors += it }
            }
        ) { /* Never confirm the activation. */ }.use { server ->
            val subscription = server.client.asGuest()
                .command(cmdCreateProject { id = "unconfirmed-activation" })
                .observe(ClProjectCreated::class.java) { }
                .post()

            subscription shouldBe null
            server.posted.shouldBeEmpty()
        }
        errors shouldHaveSize 1
        errors.first().message shouldContain "did not confirm the activation"
    }

    @Test
    fun `be positive`() {
        val builder = Client.inProcess("activation-timeout-spec")

        shouldThrow<IllegalArgumentException> { builder.activationTimeout(0, SECONDS) }
        shouldThrow<IllegalArgumentException> { builder.activationTimeout(-1, SECONDS) }
    }

    private fun okAck(): @NonValidated Ack = Ack.newBuilder().setStatus(statusOk()).buildPartial()
}
