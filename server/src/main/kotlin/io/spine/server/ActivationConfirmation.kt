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

import io.grpc.BindableService
import io.grpc.Context
import io.grpc.Contexts
import io.grpc.ForwardingServerCall.SimpleForwardingServerCall
import io.grpc.Metadata
import io.grpc.ServerCall
import io.grpc.ServerCallHandler
import io.grpc.ServerInterceptor
import io.grpc.ServerInterceptors
import io.grpc.ServerServiceDefinition
import io.grpc.Status
import io.spine.client.grpc.SubscriptionServiceGrpc

/**
 * Tells the client that its subscription is active.
 *
 * gRPC sends the headers of a response together with its first message. So the client that
 * activates a subscription would learn nothing until the first update. The subscription service
 * calls [send] once the subscription is active, and the headers go to the client at that moment.
 *
 * The service cannot send the headers through its `StreamObserver`. That's why this object also
 * [binds][bind] the service, intercepting the calls that activate subscriptions.
 */
internal object ActivationConfirmation {

    private val currentCall = Context.key<ConfirmableCall<*, *>>("spine-subscription-activation")

    /**
     * Binds the service so that it can confirm the activation of subscriptions.
     *
     * A service other than the subscription service is bound as is.
     */
    @JvmStatic
    fun bind(service: BindableService): ServerServiceDefinition {
        val definition = service.bindService()
        val name = definition.serviceDescriptor.name
        return if (name == SubscriptionServiceGrpc.SERVICE_NAME) {
            ServerInterceptors.intercept(definition, Interceptor)
        } else {
            definition
        }
    }

    /**
     * Sends the headers of the response to the call served by the current thread.
     *
     * Does nothing if the call has sent the headers already, or is closed, or if the current
     * thread does not serve a call that activates a subscription.
     */
    fun send() {
        currentCall.get()?.confirm()
    }

    /**
     * Makes the call that activates a subscription available to [send].
     */
    private object Interceptor : ServerInterceptor {

        override fun <I : Any, O : Any> interceptCall(
            call: ServerCall<I, O>,
            headers: Metadata,
            next: ServerCallHandler<I, O>
        ): ServerCall.Listener<I> {
            val method = call.methodDescriptor.fullMethodName
            if (method != SubscriptionServiceGrpc.getActivateMethod().fullMethodName) {
                return next.startCall(call, headers)
            }
            val confirmable = ConfirmableCall(call)
            val context = Context.current().withValue(currentCall, confirmable)
            return Contexts.interceptCall(context, confirmable, headers, next)
        }
    }

    /**
     * A call that sends its headers once, either to confirm the activation or with
     * the first message.
     *
     * An update or a cancellation may come from another thread while the activation is
     * being confirmed. gRPC fails if the headers are sent twice or after the call is closed,
     * so the headers are sent under a lock, and the excessive ones are skipped.
     */
    private class ConfirmableCall<I : Any, O : Any>(
        delegate: ServerCall<I, O>
    ) : SimpleForwardingServerCall<I, O>(delegate) {

        private var headersDone = false

        fun confirm() = sendHeaders(Metadata())

        @Synchronized
        override fun sendHeaders(headers: Metadata) {
            if (!headersDone) {
                headersDone = true
                super.sendHeaders(headers)
            }
        }

        override fun close(status: Status, trailers: Metadata) {
            // Closing an in-process call may run the code of the client, so it goes without a lock.
            synchronized(this) { headersDone = true }
            super.close(status, trailers)
        }
    }
}
