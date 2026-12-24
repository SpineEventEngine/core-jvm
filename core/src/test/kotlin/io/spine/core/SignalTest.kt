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
import io.spine.base.EventMessage
import io.spine.protobuf.AnyPacker
import io.spine.test.core.ProjectCreated
import io.spine.test.core.TaskAssigned
import io.spine.test.core.projectCreated
import io.spine.test.core.projectId
import io.spine.validation.NonValidated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Signal` should")
internal class SignalTest {

    @Test
    fun `verify type of the enclosed message`() {
        val event = stubEvent()
        event.`is`(ProjectCreated::class.java) shouldBe true
        event.`is`(EventMessage::class.java) shouldBe true
        event.`is`(TaskAssigned::class.java) shouldBe false
    }

    /**
     * Creates a stub instance of `Event` with the type [ProjectCreated].
     *
     * Some of required fields of `Event` are not populated for simplicity.
     */
    private fun stubEvent(): @NonValidated Event {
        val project = projectId { id = javaClass.name }
        val message = projectCreated { projectId = project }
        return Event.newBuilder()
            .setMessage(AnyPacker.pack(message))
            .buildPartial()
    }
}
