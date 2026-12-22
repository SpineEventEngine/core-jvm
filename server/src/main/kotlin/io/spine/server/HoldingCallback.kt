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

import io.spine.client.SubscriptionUpdate
import io.spine.server.stand.SubscriptionCallback

/**
 * Holds the updates of a subscription until it is active in all its Bounded Contexts.
 *
 * The contexts activate a subscription one by one, so an update may come from one of them
 * before the others are done. gRPC would send the headers of the response with such an update, and
 * the client would take them for a [confirmation][ActivationConfirmation] too early.
 *
 * The updates keep their order. This class calls the [delegate] without holding a lock of
 * its own, because the delegate may run the code of an in-process client.
 *
 * @param delegate The callback to pass the updates to.
 */
internal class HoldingCallback(
    private val delegate: SubscriptionCallback
) : SubscriptionCallback {

    private val held = ArrayDeque<SubscriptionUpdate>()
    private var holding = true

    override fun accept(update: SubscriptionUpdate) {
        if (!hold(update)) {
            delegate.accept(update)
        }
    }

    /**
     * Drops the held updates, and tells the delegate that the subscription has ended.
     */
    override fun onCancelled() {
        synchronized(held) {
            held.clear()
            holding = false
        }
        delegate.onCancelled()
    }

    /**
     * Passes the held updates to the delegate, and stops holding the new ones.
     */
    fun release() {
        while (true) {
            val update = nextHeld() ?: return
            delegate.accept(update)
        }
    }

    /**
     * Holds the update, unless the updates are released already.
     *
     * @return `true` if the update is held.
     */
    private fun hold(update: SubscriptionUpdate): Boolean = synchronized(held) {
        holding && held.add(update)
    }

    /**
     * Takes the next held update, or stops holding the updates if there are none left.
     */
    private fun nextHeld(): SubscriptionUpdate? = synchronized(held) {
        val next = held.removeFirstOrNull()
        if (next == null) {
            holding = false
        }
        next
    }
}
