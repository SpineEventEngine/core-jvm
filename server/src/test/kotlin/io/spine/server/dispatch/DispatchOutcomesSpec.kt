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

package io.spine.server.dispatch

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.server.dispatch.DispatchOutcomes.ignored
import io.spine.server.entity.model.EntityClass.asEntityClass
import io.spine.server.model.given.filter.ProjectTasksProjection
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`DispatchOutcomes` should")
internal class DispatchOutcomesSpec {

    @Test
    fun `tell that the argument filters of the receiver rejected the event`() {
        val receiver = asEntityClass(ProjectTasksProjection::class.java)
        val event = EventEnvelope.of(GivenEvent.arbitrary())

        val outcome = ignored(receiver, event)

        outcome.propagatedSignal shouldBe event.messageId()
        outcome.hasIgnored() shouldBe true
        val reason = outcome.ignored.reason
        reason shouldContain "`@Where` filters"
        reason shouldContain "$receiver"
        reason shouldContain "${event.messageTypeName()}"
    }
}
