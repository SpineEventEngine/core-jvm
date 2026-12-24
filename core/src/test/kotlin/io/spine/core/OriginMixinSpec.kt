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

import io.kotest.matchers.shouldBe
import io.spine.base.Time.currentTime
import io.spine.protobuf.AnyPacker
import io.spine.testing.core.given.GivenTenantId
import io.spine.testing.core.given.GivenUserId
import io.spine.type.TypeName
import io.spine.validation.FieldAwareMessage
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`OriginMixin` should")
internal class OriginMixinSpec {

    @Test
    fun `return the message ID of the origin`() {
        val eventId = Events.generateId()
        val msgId = eventMsgId(eventId)
        val origin = originFor(msgId)
        origin.messageId() shouldBe msgId
    }

    @Nested inner class
    `resolve the root message` {

        @Test
        fun `returning own message ID when there is no grand origin`() {
            val eventId = Events.generateId()
            val msgId = eventMsgId(eventId)
            val origin = originFor(msgId)
            origin.root() shouldBe msgId
        }

        @Test
        fun `traversing grand origins to find the root`() {
            val rootEventId = Events.generateId()
            val rootMsgId = eventMsgId(rootEventId)

            val rootOrigin = originFor(rootMsgId)

            val childEventId = Events.generateId()
            val childMsgId = eventMsgId(childEventId)
            val childOrigin = origin {
                message = childMsgId
                actorContext = actorContext()
                grandOrigin = rootOrigin
            }

            childOrigin.root() shouldBe rootMsgId
        }

        @Test
        fun `traversing a multi-level grand origin chain`() {
            val rootEventId = Events.generateId()
            val rootMsgId = eventMsgId(rootEventId)
            val root = originFor(rootMsgId)

            val mid = origin {
                message = eventMsgId(Events.generateId())
                actorContext = actorContext()
                grandOrigin = root
            }

            val leaf = origin {
                message = eventMsgId(Events.generateId())
                actorContext = actorContext()
                grandOrigin = mid
            }

            leaf.root() shouldBe rootMsgId
        }
    }

    @Test
    fun `readValue on Origin dispatches to each field by index`() {
        val eventId = Events.generateId()
        val origin = originFor(eventMsgId(eventId))
        val fa = origin as FieldAwareMessage
        origin.descriptorForType.fields.forEach { field ->
            fa.readValue(field)
        }
    }

    private fun actorContext(): ActorContext =
        actorContext {
            actor = GivenUserId.newUuid()
            timestamp = currentTime()
            tenantId = GivenTenantId.generate()
        }

    private fun eventMsgId(eventId: EventId): MessageId =
        messageId {
            id = AnyPacker.pack(eventId)
            typeName = TypeName.ofEnclosed(id).value()
        }

    private fun originFor(msgId: MessageId): Origin =
        origin {
            message = msgId
            actorContext = actorContext()
        }
}
