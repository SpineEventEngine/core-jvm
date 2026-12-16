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

package io.spine.server.command

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldStartWith
import io.spine.base.EventMessage
import io.spine.test.command.CmdAddTask
import io.spine.test.route.RegisterUser
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`SingleCommandAssignee` should")
internal class SingleCommandAssigneeSpec {

    @Test
    fun `refuse a class which handles more than one command, naming the nested class`() {
        val error = shouldThrow<IllegalStateException> { GreedyAssignee() }

        error.message shouldStartWith "`io.spine.server.command.SingleCommandAssigneeSpec" +
                ".GreedyAssignee` handles too many commands: ["
    }

    private class GreedyAssignee : SingleCommandAssignee<RegisterUser>() {

        @Assign
        override fun handle(command: RegisterUser): Iterable<EventMessage> = listOf()

        @Assign
        fun handle(@Suppress("UNUSED_PARAMETER") command: CmdAddTask): Iterable<EventMessage> =
            listOf()
    }
}
