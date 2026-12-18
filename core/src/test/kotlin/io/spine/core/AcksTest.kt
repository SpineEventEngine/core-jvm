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
import io.spine.core.Acks.toCommandId
import io.spine.core.Responses.statusOk
import io.spine.protobuf.pack
import io.spine.testing.UtilityClassTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("`Acks` utility class should")
internal class AcksTest : UtilityClassTest<Acks>(Acks::class.java) {

    fun newAck(signalId: SignalId): Ack = ack {
        messageId = signalId.pack()
        status = statusOk()
    }

    @Nested
    internal inner class `obtain 'CommandId'` {

        @Test
        fun `returning ID value`() {
            val commandId = CommandId.generate()
            val ack = newAck(commandId)
            toCommandId(ack) shouldBe commandId
        }

        @Test
        fun `throw 'IllegalArgumentException' if 'messageId' is not 'CommandId'`() {
            assertThrows<IllegalArgumentException> {
                toCommandId(newAck(Events.generateId()))
            }
        }
    }
}
