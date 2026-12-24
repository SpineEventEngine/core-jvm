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

import com.google.protobuf.util.Timestamps
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.base.Time.currentTime
import io.spine.core.Commands.ensureMessage
import io.spine.core.Commands.idStringifier
import io.spine.core.Commands.sort
import io.spine.protobuf.AnyPacker
import io.spine.test.core.createProject
import io.spine.test.core.projectId
import io.spine.testing.UtilityClassTest
import io.spine.testing.core.given.GivenCommandContext
import io.spine.testing.core.given.GivenUserId
import io.spine.validation.NonValidated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`Commands` utility should")
internal class CommandsSpec : UtilityClassTest<Commands>(Commands::class.java) {

    @Nested inner class
    `ensure command message` {

        @Test
        fun `returning enclosed message from a 'Command'`() {
            val command = stubCommand()
            val message = ensureMessage(command)
            message shouldNotBe null
        }

        @Test
        fun `returning enclosed message from an 'Any'`() {
            val project = projectId { id = "ensure-any-test" }
            val original = createProject { id = project }
            val packed = AnyPacker.pack(original)
            val message = ensureMessage(packed)
            message shouldBe original
        }
    }

    @Test
    fun `return command ID value as string`() {
        val id = CommandId.generate()
        id.value() shouldNotBe null
        id.value().isNotBlank() shouldBe true
    }

    @Test
    fun `return a stringifier for command IDs`() {
        idStringifier() shouldNotBe null
    }

    @Test
    fun `round-trip command ID through stringifier`() {
        val id = CommandId.generate()
        val str = idStringifier().convert(id)
        val restored = idStringifier().reverse().convert(str)
        restored shouldBe id
    }

    @Nested inner class
    `sort commands by timestamp` {

        @Test
        fun `ordering older commands first`() {
            val earlier = Timestamps.fromSeconds(1000)
            val later = Timestamps.fromSeconds(2000)
            val c1 = stubCommandWithTime(later)
            val c2 = stubCommandWithTime(earlier)
            val commands = mutableListOf(c1, c2)
            sort(commands)
            commands[0].timestamp() shouldBe earlier
            commands[1].timestamp() shouldBe later
        }

        @Test
        fun `leaving an already-sorted list unchanged`() {
            val t1 = Timestamps.fromSeconds(100)
            val t2 = Timestamps.fromSeconds(200)
            val c1 = stubCommandWithTime(t1)
            val c2 = stubCommandWithTime(t2)
            val commands = mutableListOf(c1, c2)
            sort(commands)
            commands[0].timestamp() shouldBe t1
            commands[1].timestamp() shouldBe t2
        }
    }

    private fun stubCommand(): @NonValidated Command {
        val project = projectId { id = javaClass.name }
        val msg = createProject { id = project }
        val context = GivenCommandContext.withRandomActor()
        return Command.newBuilder()
            .setId(CommandId.generate())
            .setMessage(AnyPacker.pack(msg))
            .setContext(context)
            .buildPartial()
    }

    private fun stubCommandWithTime(
        timestamp: com.google.protobuf.Timestamp
    ): @NonValidated Command {
        val project = projectId { id = "sort-test" }
        val msg = createProject { id = project }
        val actor = GivenUserId.newUuid()
        val context = GivenCommandContext.withActorAndTime(actor, timestamp)
        return Command.newBuilder()
            .setId(CommandId.generate())
            .setMessage(AnyPacker.pack(msg))
            .setContext(context)
            .buildPartial()
    }
}
