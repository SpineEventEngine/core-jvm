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

package io.spine.server.stand

import com.google.protobuf.copy
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldBeSingleton
import io.kotest.matchers.collections.shouldContainExactly
import io.spine.client.Filters.all
import io.spine.client.Filters.eq
import io.spine.client.Targets.allOf
import io.spine.client.Targets.composeTarget
import io.spine.core.EventContext
import io.spine.core.copy
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscription
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscriptionProjectId
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.test.event.ProjectCreated
import io.spine.test.event.projectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`SubscriptionRecord` of a subscription to events should")
internal class SubscriptionRecordEventSpec {

    private val eventType = ProjectCreated::class.java
    private val event = GivenEvent.withMessage(
        projectCreated { projectId = subscriptionProjectId("created-project") }
    )

    @Test
    fun `put only the message of an event into the update`() {
        val record = SubscriptionRecord.of(subscription(allOf(eventType)))

        val updates = record.detectUpdates(EventEnvelope.of(event))

        updates.shouldBeSingleton {
            it.eventUpdates.messageList shouldContainExactly listOf(event.message)
        }
    }

    @Test
    fun `match an event by a field of its context`() {
        val byTime = eq(EventContext.Field.timestamp(), event.context.timestamp)
        val target = composeTarget(eventType, null, setOf(all(byTime)))
        val record = SubscriptionRecord.of(subscription(target))
        val another = event.copy {
            context = context.copy {
                timestamp = timestamp.copy { seconds = seconds - 1 }
            }
        }

        record.detectUpdates(EventEnvelope.of(another)).shouldBeEmpty()
        record.detectUpdates(EventEnvelope.of(event)).shouldBeSingleton {
            it.eventMessages() shouldContainExactly listOf(event.enclosedMessage())
        }
    }
}
