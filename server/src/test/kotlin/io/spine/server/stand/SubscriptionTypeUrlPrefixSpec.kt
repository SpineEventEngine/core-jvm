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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.spine.client.SubscriptionUpdate
import io.spine.client.Target
import io.spine.client.Targets.allOf
import io.spine.client.Targets.someOf
import io.spine.core.eventId
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectCreatedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.projectWithName
import io.spine.server.stand.given.SubscriptionRecordTestEnv.stateChangedEnvelope
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscription
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.server.type.given.earlierUrl
import io.spine.server.type.given.withEarlierPrefix
import io.spine.server.type.typeNameIn
import io.spine.test.aggregate.AggProject
import io.spine.test.event.ProjectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that a client may send type URLs with a prefix that differs from the one
 * the server writes.
 */
@DisplayName("A subscription with another type URL prefix should")
internal class SubscriptionTypeUrlPrefixSpec {

    @Nested inner class
    `get the updates of an entity state` {

        private val project = projectWithName("Subscribed")
        private val another = projectWithName("Another")

        @Test
        fun `of the target type`() {
            val target = allOf(AggProject::class.java).fromEarlierClient()

            updatesOf(target, changedTo(project)) shouldHaveSize 1
        }

        @Test
        fun `with the requested ID`() {
            val target = someOf(AggProject::class.java, setOf(project.id)).fromEarlierClient()

            updatesOf(target, changedTo(project)) shouldHaveSize 1
            updatesOf(target, changedTo(another)).shouldBeEmpty()
        }

        private fun changedTo(state: AggProject): EventEnvelope =
            stateChangedEnvelope(state.id, AggProject.getDefaultInstance(), state)
    }

    @Nested inner class
    `get the events` {

        private val eventId = GivenEvent.someId()

        @Test
        fun `of the target type`() {
            val target = allOf(ProjectCreated::class.java).fromEarlierClient()

            updatesOf(target, projectCreatedEnvelope(eventId)) shouldHaveSize 1
        }

        @Test
        fun `with the requested ID`() {
            val target = someOf(ProjectCreated::class.java, setOf(eventId)).fromEarlierClient()
            val anotherId = eventId { value = "another-event" }

            updatesOf(target, projectCreatedEnvelope(eventId)) shouldHaveSize 1
            updatesOf(target, projectCreatedEnvelope(anotherId)).shouldBeEmpty()
        }
    }
}

/**
 * Returns the updates that a subscription to the target gets from the given event.
 */
private fun updatesOf(target: Target, event: EventEnvelope): List<SubscriptionUpdate> {
    val updates = mutableListOf<SubscriptionUpdate>()
    val record = SubscriptionRecord.of(subscription(target))
    record.activate { updates.add(it) }
    record.update(event)
    return updates
}

/**
 * Returns this target as a client of an earlier version sends it: the type URLs of
 * the target and of the packed IDs have another prefix.
 */
private fun Target.fromEarlierClient(): Target {
    val builder = toBuilder().setType(typeNameIn(type).earlierUrl())
    if (hasFilters()) {
        val ids = builder.filtersBuilder.idFilterBuilder
        ids.idList
            .map { it.withEarlierPrefix() }
            .forEachIndexed { index, id -> ids.setId(index, id) }
    }
    return builder.build()
}
