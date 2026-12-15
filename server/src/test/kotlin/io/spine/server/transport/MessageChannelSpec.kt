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

package io.spine.server.transport

import io.kotest.matchers.shouldBe
import io.spine.core.Event
import io.spine.server.transport.MessageChannel.channelIdFor
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("`MessageChannel` should")
internal class MessageChannelSpec {

    @Test
    fun `have an ID with the plain name of the message type`() {
        val id = channelIdFor(TypeName.of(Event::class.java))

        id shouldBe channelId { targetType = NAME }
    }

    @ParameterizedTest(name = "tell the message type by `{0}` in its ID")
    @ValueSource(strings = [NAME, "p/$NAME", "type.spine.io/$NAME"])
    fun `tell the message type, whatever its form in the ID is`(value: String) {
        val channel = StubChannel(channelId { targetType = value })

        channel.targetType() shouldBe TypeName.of(Event::class.java)
    }

    /**
     * A channel that only has an ID.
     */
    private class StubChannel(id: ChannelId) : AbstractChannel(id) {
        override fun isStale(): Boolean = false
        override fun close() = Unit
    }

    private companion object {

        /**
         * The name of the type of the messages in the channels.
         */
        const val NAME = "spine.core.Event"
    }
}
