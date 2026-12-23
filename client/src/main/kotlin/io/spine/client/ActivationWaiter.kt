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
import io.grpc.StatusRuntimeException
import io.grpc.stub.ClientCallStreamObserver
import io.grpc.stub.ClientResponseObserver
import io.grpc.stub.StreamObserver
import io.spine.client.ActivationWaiter.Phase.CONFIRMED
import io.spine.client.ActivationWaiter.Phase.ENDED
import io.spine.client.ActivationWaiter.Phase.IN_USE
import io.spine.client.ActivationWaiter.Phase.WAITING
import io.spine.client.SubscriptionUpdate.UpdateCase.UPDATE_NOT_SET
import io.spine.core.Response
import io.spine.type.shortDebugString
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicReference

/**
 * Observes the updates of a subscription, and waits until the server activates it.
 *
 * The server confirms the activation with a [SubscriptionUpdate] that has the `OK` response, and
 * carries neither entity states nor events. The entity states and events go to the [delegate].
 *
 * If the stream of updates ends before [await] tells that the subscription is active,
 * the [delegate] receives an error, even if the server ended the stream normally.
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

    private val phase = AtomicReference(WAITING)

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
        return inTime && phase.compareAndSet(CONFIRMED, IN_USE)
    }

    override fun onNext(update: SubscriptionUpdate) {
        if (update.updateCase != UPDATE_NOT_SET) {
            delegate.onNext(update)
            return
        }
        if (update.response.isOk) {
            phase.compareAndSet(WAITING, CONFIRMED)
            settled.countDown()
        } else {
            refuse(update.response)
        }
    }

    /**
     * Cancels the call because the server answered with something other than `OK`.
     *
     * The [delegate] then receives the error.
     */
    private fun refuse(response: Response) {
        phase.set(ENDED)
        val message = "The server did not acknowledge the subscription." +
                " The response: `${response.shortDebugString()}`."
        call.cancel(message, null)
    }

    override fun onError(t: Throwable) {
        phase.set(ENDED)
        settleAfter { delegate.onError(t) }
    }

    override fun onCompleted() {
        val previous = phase.getAndSet(ENDED)
        settleAfter {
            if (previous == IN_USE) {
                delegate.onCompleted()
            } else {
                delegate.onError(endedEarly())
            }
        }
    }

    /**
     * Lets the delegate handle the end of the stream before [await] returns.
     */
    private fun settleAfter(handle: () -> Unit) {
        try {
            handle()
        } finally {
            settled.countDown()
        }
    }

    private fun endedEarly(): StatusRuntimeException =
        Status.CANCELLED
            .withDescription("The stream of updates ended during the activation.")
            .asRuntimeException()

    /**
     * The phases of the subscription, as the client sees them.
     */
    private enum class Phase {

        /** The server has not confirmed the activation yet. */
        WAITING,

        /** The server confirmed the activation, but [await] has not returned yet. */
        CONFIRMED,

        /** The caller of [await] knows that the subscription is active. */
        IN_USE,

        /** The stream of updates ended. */
        ENDED
    }
}
