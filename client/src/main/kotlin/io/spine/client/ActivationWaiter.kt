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

package io.spine.client

import io.grpc.Status
import io.grpc.stub.ClientCallStreamObserver
import io.grpc.stub.ClientResponseObserver
import io.grpc.stub.StreamObserver
import io.spine.client.SubscriptionUpdate.UpdateCase.UPDATE_NOT_SET
import java.util.concurrent.CountDownLatch

/**
 * Observes the updates of a subscription, and waits until the server activates it.
 *
 * The server confirms the activation with a [SubscriptionUpdate] that carries neither entity
 * states nor events. Everything else goes to the [delegate].
 *
 * An instance serves one call, which must be made before calling [await].
 *
 * @param delegate The observer of the updates.
 * @param timeout How long to wait for the confirmation.
 */
internal class ActivationWaiter(
    private val delegate: StreamObserver<SubscriptionUpdate>,
    private val timeout: Timeout
) : ClientResponseObserver<Subscription, SubscriptionUpdate> {

    private lateinit var call: ClientCallStreamObserver<Subscription>

    /**
     * Opens when the server confirms the activation, or the stream of updates ends.
     */
    private val settled = CountDownLatch(1)

    @Volatile
    private var active = false

    override fun beforeStart(requestStream: ClientCallStreamObserver<Subscription>) {
        call = requestStream
    }

    /**
     * Blocks the current thread until the subscription is active, or the stream ends.
     *
     * If the server does not confirm the activation in time, or the current thread is
     * interrupted, cancels the call. The [delegate] then receives the error.
     *
     * @return `true` if the subscription is active.
     * @throws io.grpc.StatusRuntimeException If the current thread is interrupted.
     */
    fun await(): Boolean {
        val inTime = try {
            settled.await(timeout.value(), timeout.unit())
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            val message = "Interrupted while waiting for the activation of the subscription."
            call.cancel(message, e)
            throw Status.CANCELLED.withDescription(message)
                .withCause(e)
                .asRuntimeException()
        }
        if (!inTime) {
            val message = "The server did not confirm the activation" +
                    " of the subscription in time: `$timeout`."
            call.cancel(message, null)
        }
        return inTime && active
    }

    override fun onNext(update: SubscriptionUpdate) {
        if (update.updateCase == UPDATE_NOT_SET) {
            active = true
            settled.countDown()
        } else {
            delegate.onNext(update)
        }
    }

    override fun onError(t: Throwable) = end { delegate.onError(t) }

    override fun onCompleted() = end { delegate.onCompleted() }

    /**
     * Lets the delegate handle the end of the stream before [await] returns.
     */
    private fun end(handle: () -> Unit) {
        active = false
        try {
            handle()
        } finally {
            settled.countDown()
        }
    }
}
