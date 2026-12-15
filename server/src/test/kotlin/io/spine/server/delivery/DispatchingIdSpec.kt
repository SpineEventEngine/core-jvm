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

package io.spine.server.delivery

import com.google.common.testing.EqualsTester
import io.spine.core.BoundedContextNames
import io.spine.server.delivery.given.TestInboxMessages.toDeliver
import io.spine.server.type.given.inEarlierForm
import io.spine.test.delivery.Calc
import io.spine.test.delivery.DTask
import io.spine.type.TypeName
import io.spine.type.TypeUrl
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements [DispatchingIdTest] with the cases of the context of a message,
 * and of the messages stored by the earlier versions of the framework.
 */
@DisplayName("`DispatchingId` should")
internal class DispatchingIdSpec {

    @Test
    fun `tell apart the messages of one signal and target stored in different contexts`() {
        val message = toDeliver("some-task", TypeUrl.of(DTask::class.java))
        val inAnotherContext = message.copy {
            context = BoundedContextNames.newName("AnotherContext")
        }

        EqualsTester()
            .addEqualityGroup(DispatchingId(message), DispatchingId(message))
            .addEqualityGroup(DispatchingId(inAnotherContext))
            .testEquals()
    }

    @Test
    fun `tell apart the messages of one signal sent to different targets`() {
        val message = toDeliver("some-task", TypeUrl.of(DTask::class.java))
        val toAnotherId = message.copy {
            inboxId = InboxIds.wrap("another-task", TypeName.of(DTask::class.java))
        }
        val toAnotherType = message.copy {
            inboxId = InboxIds.wrap("some-task", TypeName.of(Calc::class.java))
        }

        EqualsTester()
            .addEqualityGroup(DispatchingId(message))
            .addEqualityGroup(DispatchingId(toAnotherId))
            .addEqualityGroup(DispatchingId(toAnotherType))
            .testEquals()
    }

    @Test
    fun `equal the ID of the same message stored by an earlier version of the framework`() {
        val message = toDeliver("some-task", TypeUrl.of(DTask::class.java))
        val storedEarlier = message.inEarlierForm()

        EqualsTester()
            .addEqualityGroup(DispatchingId(message), DispatchingId(storedEarlier))
            .testEquals()
    }
}
