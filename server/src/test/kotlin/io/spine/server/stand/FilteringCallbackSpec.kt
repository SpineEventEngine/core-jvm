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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.client.SubscriptionUpdate
import io.spine.server.stand.given.SubscriptionRecordTestEnv.subscription
import io.spine.server.stand.given.readSideFilter
import io.spine.test.aggregate.AggProject
import io.spine.validation.NonValidated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests what [FilteringCallback] does besides filtering.
 *
 * `SubscriptionRecordFilteringSpec` tests the filtering of the updates.
 */
@DisplayName("`FilteringCallback` should")
internal class FilteringCallbackSpec {

    private val received = mutableListOf<SubscriptionUpdate>()
    private var cancellations = 0

    private val wrapped = object : SubscriptionCallback {

        override fun accept(update: SubscriptionUpdate) {
            received.add(update)
        }

        override fun onCancelled() {
            cancellations++
        }
    }

    private val removingProjects = readSideFilter<AggProject> { _, _ -> null }
    private val callback = FilteringCallback(wrapped, ReadSideFilters.of(listOf(removingProjects)))

    @Test
    fun `tell the callback it wraps about the cancellation`() {
        callback.onCancelled()

        cancellations shouldBe 1
    }

    @Test
    fun `pass an update that has neither entity states nor events as it is`() {
        val update: @NonValidated SubscriptionUpdate = SubscriptionUpdate.newBuilder()
            .setSubscription(subscription())
            .buildPartial()

        callback.accept(update)

        received.single() shouldBeSameInstanceAs update
    }
}
