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

package io.spine.server

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.client.SubscriptionUpdate
import io.spine.server.stand.SubscriptionCallback
import io.spine.validation.NonValidated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`HoldingCallback` should")
internal class HoldingCallbackSpec {

    private val delegate = RecordingCallback()
    private val callback = HoldingCallback(delegate)

    @Test
    fun `hold the updates until they are released`() {
        callback.accept(update(1))
        callback.accept(update(2))
        delegate.received.shouldBeEmpty()

        callback.release()
        callback.accept(update(3))

        delegate.received shouldContainExactly listOf(update(1), update(2), update(3))
    }

    @Test
    fun `keep the order of an update that comes while the held ones are released`() {
        delegate.onFirst = { callback.accept(update(3)) }
        callback.accept(update(1))
        callback.accept(update(2))

        callback.release()

        delegate.received shouldContainExactly listOf(update(1), update(2), update(3))
    }

    @Test
    fun `drop the held updates of a cancelled subscription`() {
        callback.accept(update(1))

        callback.onCancelled()
        callback.release()

        delegate.received.shouldBeEmpty()
        delegate.cancelled shouldBe true
    }

    private fun update(index: Int): @NonValidated SubscriptionUpdate =
        SubscriptionUpdate.newBuilder()
            .setTargetIndex(index)
            .buildPartial()

    /**
     * Records the updates, calling [onFirst] when it receives the first of them.
     */
    private class RecordingCallback : SubscriptionCallback {

        val received = mutableListOf<SubscriptionUpdate>()
        var cancelled = false
        var onFirst: () -> Unit = {}

        override fun accept(update: SubscriptionUpdate) {
            received += update
            if (received.size == 1) {
                onFirst()
            }
        }

        override fun onCancelled() {
            cancelled = true
        }
    }
}
