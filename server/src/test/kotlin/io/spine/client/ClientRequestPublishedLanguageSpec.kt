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

import com.google.common.collect.ImmutableList
import io.spine.server.BoundedContextBuilder
import io.spine.test.client.ClientTestContext
import io.spine.test.unpublished.Locomotive
import io.spine.test.unpublished.command.Halt
import io.spine.test.unpublished.event.WheelsKnocked
import io.spine.testing.logging.mute.MuteLogging
import io.spine.type.UnpublishedLanguageException
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MuteLogging
@DisplayName("`ClientRequest` should prohibit using `internal_type` messages when")
internal class ClientRequestPublishedLanguageSpec : AbstractClientTest() {

    private lateinit var request: ClientRequest

    override fun contexts(): List<BoundedContextBuilder> =
        ImmutableList.of(ClientTestContext.users())

    @BeforeEach
    fun createRequest() {
        request = client().asGuest()
    }

    @Test
    fun `sending commands`() {
        val cmd = Halt.newBuilder().setValue(true).build()

        assertThrows<UnpublishedLanguageException> {
            request.command(cmd)
        }
    }

    @Test
    fun `subscribing to entity states`() {
        assertThrows<UnpublishedLanguageException> {
            request.subscribeTo(Locomotive::class.java)
        }
    }

    @Test
    fun `subscribing to events`() {
        assertThrows<UnpublishedLanguageException> {
            request.subscribeToEvent(WheelsKnocked::class.java)
        }
    }

    @Test
    fun `running queries`() {
        val query = Locomotive.query().name().`is`("M-497").build()
        assertThrows<UnpublishedLanguageException> {
            request.run(query)
        }
    }
}
