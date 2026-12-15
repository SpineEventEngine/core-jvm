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

import com.google.protobuf.Timestamp
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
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
import io.spine.testing.time.Past.minutesAgo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`CatchUpMessageComparator` should")
internal class CatchUpMessageComparatorSpec {

    private val comparator = CatchUpMessageComparator()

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
        val start = messageWith(started.withEarlierPrefix())

        sorted(older, start) shouldContainExactly listOf(start, older)
        sorted(start, older) shouldContainExactly listOf(start, older)
    }

    @Test
    fun `order two starts chronologically, whatever their order in the batch`() {
        val earlier = messageWith(startedAt(minutesAgo(10)).withEarlierPrefix())
        val later = messageWith(startedAt(minutesAgo(5)))

        sorted(earlier, later) shouldContainExactly listOf(earlier, later)
        sorted(later, earlier) shouldContainExactly listOf(earlier, later)
    }

    @Test
    fun `find the messages with the same start equal`() {
        val start = messageWith(started)
        val toAnotherTarget = messageWith(started)
        val storedEarlier = messageWith(started.withEarlierPrefix())

        comparator.compare(start, toAnotherTarget) shouldBe 0
        comparator.compare(start, storedEarlier) shouldBe 0
        comparator.compare(storedEarlier, start) shouldBe 0
    }

    @Test
    fun `put the start before a command`() {
        val start = messageWith(started)
        val command = catchingUp("comparator-target", CounterView.projectionType(), minutesAgo(60))

        sorted(command, start) shouldContainExactly listOf(start, command)
        sorted(start, command) shouldContainExactly listOf(start, command)
    }

    private fun startedAt(time: Timestamp): Event = started.copy {
        context = context.copy { timestamp = time }
    }

    private fun Event.withEarlierPrefix(): Event = copy { message = message.withEarlierPrefix() }

    private fun sorted(vararg messages: InboxMessage): List<InboxMessage> =
        messages.sortedWith(comparator)

    private fun messageWith(event: Event): InboxMessage =
        catchingUp("comparator-target", CounterView.projectionType()).copy {
            this.event = event
        }
}
