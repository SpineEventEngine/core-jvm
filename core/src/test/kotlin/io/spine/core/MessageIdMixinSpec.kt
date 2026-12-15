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

package io.spine.core

import com.google.protobuf.copy
import io.kotest.matchers.shouldBe
import io.spine.protobuf.AnyPacker
import io.spine.testing.core.given.GivenVersion
import io.spine.type.TypeName
import io.spine.validation.FieldAwareMessage
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import io.kotest.assertions.throwables.shouldThrow

@DisplayName("`MessageIdMixin` should")
internal class MessageIdMixinSpec {

    @Nested inner class
    `identify an event message ID` {

        @Test
        fun `returning true for an event ID`() {
            val msgId = eventMessageId()
            msgId.isEvent shouldBe true
        }

        @Test
        fun `returning false for a command ID`() {
            val msgId = commandMessageId()
            msgId.isEvent shouldBe false
        }

        @Test
        fun `unpacking the event ID`() {
            val eventId = Events.generateId()
            val msgId = eventMessageId(eventId)
            msgId.asEventId() shouldBe eventId
        }

        @Test
        fun `whatever the prefix of the type URL of the packed ID`() {
            val eventId = Events.generateId()
            val msgId = eventMessageId(eventId).withEarlierPrefix()
            msgId.isEvent shouldBe true
            msgId.isCommand shouldBe false
            msgId.asEventId() shouldBe eventId
        }

        @Test
        fun `throwing when not an event ID`() {
            val msgId = commandMessageId()
            val failure = shouldThrow<IllegalStateException> { msgId.asEventId() }
            failure.message shouldBe "`spine.core.CommandId` is not an event ID."
        }
    }

    @Nested inner class
    `identify a command message ID` {

        @Test
        fun `returning true for a command ID`() {
            val msgId = commandMessageId()
            msgId.isCommand shouldBe true
        }

        @Test
        fun `returning false for an event ID`() {
            val msgId = eventMessageId()
            msgId.isCommand shouldBe false
        }

        @Test
        fun `unpacking the command ID`() {
            val commandId = CommandId.generate()
            val msgId = commandMessageId(commandId)
            msgId.asCommandId() shouldBe commandId
        }

        @Test
        fun `whatever the prefix of the type URL of the packed ID`() {
            val commandId = CommandId.generate()
            val msgId = commandMessageId(commandId).withEarlierPrefix()
            msgId.isCommand shouldBe true
            msgId.isEvent shouldBe false
            msgId.asCommandId() shouldBe commandId
        }

        @Test
        fun `throwing when not a command ID`() {
            val msgId = eventMessageId()
            val failure = shouldThrow<IllegalStateException> { msgId.asCommandId() }
            failure.message shouldBe "`spine.core.EventId` is not a command ID."
        }
    }

    @Test
    fun `unpack the underlying message ID`() {
        val eventId = Events.generateId()
        val msgId = eventMessageId(eventId)
        msgId.id() shouldBe eventId
    }

    @Test
    fun `create a copy with version applied`() {
        val msgId = eventMessageId()
        val version = GivenVersion.withNumber(5)
        val withVersion = msgId.withVersion(version)
        withVersion.id shouldBe msgId.id
        withVersion.typeName shouldBe msgId.typeName
        withVersion.version shouldBe version
    }

    @Test
    fun `readValue on MessageId dispatches to each field by index`() {
        val msgId = eventMessageId()
        val fa = msgId as FieldAwareMessage
        msgId.descriptorForType.fields.forEach { field ->
            fa.readValue(field)
        }
    }

    @Test
    fun `tell that a message with no ID is neither an event nor a command`() {
        val msgId = MessageId.getDefaultInstance()
        msgId.isEvent shouldBe false
        msgId.isCommand shouldBe false
    }

    /**
     * Returns this ID as the earlier versions of the framework packed it.
     */
    private fun MessageId.withEarlierPrefix(): MessageId {
        val earlierUrl = "type.spine.io/" + TypeName.ofEnclosed(id).value()
        return copy { id = id.copy { typeUrl = earlierUrl } }
    }

    private fun eventMessageId(eventId: EventId = Events.generateId()): MessageId =
        messageId {
            id = AnyPacker.pack(eventId)
            typeName = TypeName.ofEnclosed(id).value()
        }

    private fun commandMessageId(commandId: CommandId = CommandId.generate()): MessageId =
        messageId {
            id = AnyPacker.pack(commandId)
            typeName = TypeName.ofEnclosed(id).value()
        }
}
