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

import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.ClientCall
import io.grpc.ClientInterceptor
import io.grpc.ForwardingClientCall.SimpleForwardingClientCall
import io.grpc.ForwardingClientCallListener.SimpleForwardingClientCallListener
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.grpc.Status
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeoutException

/**
 * Waits until the server activates a subscription.
 *
 * The server confirms the activation by sending the headers of the response. The updates come
 * after them. If the call has ended, with or without the headers, the subscription is not active.
 *
 * An instance serves one call, which must be made before calling [await].
 *
 * @param timeout How long to wait for the confirmation.
 */
internal class ActivationWaiter(private val timeout: Duration) : ClientInterceptor {

    private val activated = CompletableFuture<Boolean>()
    private lateinit var activation: ClientCall<*, *>

    /**
     * Tells if the call has ended, even if the server confirmed the activation before that.
     */
    @Volatile
    private var closed = false

    override fun <I : Any, O : Any> interceptCall(
        method: MethodDescriptor<I, O>,
        options: CallOptions,
        next: Channel
    ): ClientCall<I, O> {
        val call = object : SimpleForwardingClientCall<I, O>(next.newCall(method, options)) {
            override fun start(listener: Listener<O>, headers: Metadata) =
                super.start(OutcomeListener(listener), headers)
        }
        activation = call
        return call
    }

    /**
     * Blocks the current thread until the subscription is active, or the call ends.
     *
     * If the server does not confirm the activation in time, or the current thread is
     * interrupted, cancels the call. The observer of the call then receives the error.
     *
     * @return `true` if the subscription is active.
     * @throws io.grpc.StatusRuntimeException If the current thread is interrupted.
     */
    fun await(): Boolean = try {
        activated.get(timeout.toMillis(), MILLISECONDS) && !closed
    } catch (_: TimeoutException) {
        // The confirmation may come right after the timeout. Then it wins.
        if (activated.complete(false)) {
            val message = "The server did not confirm the activation" +
                    " of the subscription in ${timeout.toMillis()} ms."
            val cause = Status.DEADLINE_EXCEEDED.withDescription(message).asRuntimeException()
            activation.cancel(message, cause)
        }
        activated.join() && !closed
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        val message = "Interrupted while waiting for the activation of the subscription."
        activation.cancel(message, e)
        throw Status.CANCELLED.withDescription(message)
            .withCause(e)
            .asRuntimeException()
    }

    /**
     * Learns the outcome of the activation, passing everything to the given listener.
     */
    private inner class OutcomeListener<O : Any>(
        listener: ClientCall.Listener<O>
    ) : SimpleForwardingClientCallListener<O>(listener) {

        override fun onHeaders(headers: Metadata) {
            activated.complete(true)
            super.onHeaders(headers)
        }

        /**
         * If the server ends the call, lets the observer handle that before [await] returns.
         */
        override fun onClose(status: Status, trailers: Metadata) {
            closed = true
            try {
                super.onClose(status, trailers)
            } finally {
                activated.complete(false)
            }
        }
    }
}
