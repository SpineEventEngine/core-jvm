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

import io.kotest.matchers.collections.shouldContainExactly
import io.spine.core.Event
import io.spine.core.copy
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.delivery.event.catchUpStarted
import io.spine.server.delivery.given.CounterView
import io.spine.server.delivery.given.TestInboxMessages.catchingUp
import io.spine.server.type.given.GivenEvent
import io.spine.server.type.given.withEarlierPrefix
import io.spine.test.delivery.DCounter
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`CatchUpMessageComparator` should")
internal class CatchUpMessageComparatorSpec {

    private val events = TestEventFactory.newInstance(TestActorRequestFactory(javaClass))

    /** A message received long before the start of the catch-up. */
    private val older = messageWith(GivenEvent.occurredMinutesAgo(60))

    private val started = events.createEvent(
        catchUpStarted {
            id = catchUpId {
                uuid = "comparator-spec"
                projectionType = pack(DCounter.getDefaultInstance()).typeUrl
            }
        }
    )

    @Test
    fun `put the start of the catch-up on top`() {
        val start = messageWith(started)

        sorted(older, start) shouldContainExactly listOf(start, older)
    }

    @Test
    fun `put the start on top, whatever the prefix of its type URL`() {
        val start = messageWith(started.copy { message = message.withEarlierPrefix() })

        sorted(older, start) shouldContainExactly listOf(start, older)
        sorted(start, older) shouldContainExactly listOf(start, older)
    }

    private fun sorted(vararg messages: InboxMessage): List<InboxMessage> =
        messages.sortedWith(CatchUpMessageComparator())

    private fun messageWith(event: Event): InboxMessage =
        catchingUp("comparator-target", CounterView.projectionType()).copy {
            this.event = event
        }
}
