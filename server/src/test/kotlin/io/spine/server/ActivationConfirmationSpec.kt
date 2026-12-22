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

import io.grpc.CallOptions
import io.grpc.Channel
import io.grpc.ClientCall
import io.grpc.ClientInterceptor
import io.grpc.ClientInterceptors
import io.grpc.ForwardingClientCall.SimpleForwardingClientCall
import io.grpc.ForwardingClientCallListener.SimpleForwardingClientCallListener
import io.grpc.Metadata
import io.grpc.MethodDescriptor
import io.grpc.stub.StreamObserver
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.grpc.SubscriptionServiceGrpc
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.given.SubscriptionServer
import io.spine.server.given.UpdateStream
import io.spine.server.stand.SubscriptionCallback
import io.spine.test.client.tasks.event.CTaskCreated
import io.spine.test.client.users.event.UserLoggedIn
import io.spine.testing.logging.mute.MuteLogging
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@MuteLogging
@DisplayName("`SubscriptionService` should confirm the activation of a subscription")
internal class ActivationConfirmationSpec {

    private val server = SubscriptionServer()
    private val headers = HeadersCounter()

    @AfterEach
    fun closeServer() = server.close()

    @Test
    fun `before any update, and only once`() {
        val stream = activate(server.subscribe(UserLoggedIn::class.java))

        headers.count shouldBe 1
        stream.updates.shouldBeEmpty()

        server.logIn()

        stream.updates shouldHaveSize 1
        headers.count shouldBe 1
    }

    @Test
    fun `unless the activation fails`() {
        val subscription = server.subscribe(UserLoggedIn::class.java)
        server.cancel(subscription)

        val stream = activate(subscription)

        stream.error.shouldBeInstanceOf<Throwable>()
        headers.count shouldBe 0
    }

    @Test
    fun `only when it is active in every context, holding the earlier updates`() {
        val subscription = server.subscribe(CTaskCreated::class.java, UserLoggedIn::class.java)
        var confirmedEarly: Boolean? = null
        emitDuringActivation(subscription) { confirmedEarly = headers.count > 0 }

        val stream = activate(subscription)

        confirmedEarly shouldBe false
        headers.count shouldBe 1
        stream.updates shouldHaveSize 1
    }

    @Test
    fun `and cancel it in every context if a held update cannot be sent`() {
        val subscription = server.subscribe(CTaskCreated::class.java, UserLoggedIn::class.java)
        emitDuringActivation(subscription)
        val observer = FailingObserver()

        server.directService.activate(subscription, observer)

        observer.attempts shouldBe 1
        observer.errors shouldHaveSize 1
        server.holds(subscription) shouldBe false
    }

    /**
     * Makes the context of tasks emit an event when the subscription is activated there, but not
     * in the context of users yet.
     *
     * The contexts activate a subscription in the order of their names: tasks, then users.
     * The context of users tells the callback that was activated before about the new one, and
     * this callback causes the event.
     *
     * @param afterEvent Called after the event is emitted.
     */
    private fun emitDuringActivation(subscription: Subscription, afterEvent: () -> Unit = {}) {
        val displaced = object : SubscriptionCallback {
            override fun accept(update: SubscriptionUpdate) = Unit
            override fun onCancelled() {
                server.createTask()
                afterEvent()
            }
        }
        server.users.stand().activate(subscription, displaced, noOpObserver())
    }

    private fun activate(subscription: Subscription): UpdateStream {
        val stream = UpdateStream()
        SubscriptionServiceGrpc.newStub(ClientInterceptors.intercept(server.channel, headers))
            .activate(subscription, stream)
        return stream
    }
}

/**
 * Counts the headers of the responses.
 */
private class HeadersCounter : ClientInterceptor {

    @Volatile
    var count = 0
        private set

    override fun <I : Any, O : Any> interceptCall(
        method: MethodDescriptor<I, O>,
        options: CallOptions,
        next: Channel
    ): ClientCall<I, O> =
        object : SimpleForwardingClientCall<I, O>(next.newCall(method, options)) {
            override fun start(listener: Listener<O>, headers: Metadata) =
                super.start(object : SimpleForwardingClientCallListener<O>(listener) {
                    override fun onHeaders(headers: Metadata) {
                        count++
                        super.onHeaders(headers)
                    }
                }, headers)
        }
}

/**
 * Fails to accept any update, and records the errors that end the stream.
 */
private class FailingObserver : StreamObserver<SubscriptionUpdate> {

    var attempts = 0
        private set
    val errors = mutableListOf<Throwable>()

    override fun onNext(value: SubscriptionUpdate) {
        attempts++
        error("The update cannot be sent.")
    }

    override fun onError(t: Throwable) {
        errors += t
    }

    override fun onCompleted() = Unit
}
