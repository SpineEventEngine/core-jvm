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
import io.grpc.ManagedChannelBuilder
import io.grpc.MethodDescriptor
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.client.grpc.SubscriptionServiceGrpc
import io.spine.server.Application
import io.spine.server.Server
import io.spine.server.given.waitFor
import io.spine.test.client.ClientTestContext.tasks
import io.spine.test.client.tasks.CTask
import io.spine.test.client.tasks.CTaskId
import io.spine.test.client.tasks.command.createCTask
import io.spine.test.client.tasks.event.CTaskCreated
import io.spine.testing.core.given.GivenUserId
import io.spine.testing.server.testApplication
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicInteger
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The outcome of a command should")
internal class CommandOutcomeIgTest {

    private val scheduler = Executors.newSingleThreadScheduledExecutor()
    private val calls = CopyOnWriteArrayList<String>()

    private lateinit var application: Application
    private lateinit var server: Server
    private lateinit var client: Client

    /**
     * Connects the client over TCP, because an in-process server may activate a subscription
     * in the thread of the client.
     */
    @BeforeEach
    fun startAndConnect() {
        application = testApplication { add(tasks()) }
        server = Server.atPort(0).setApplication(application).build()
        server.start()
        val channel = ManagedChannelBuilder.forAddress("localhost", server.boundPort)
            .usePlaintext()
            .intercept(SlowActivation())
            .build()
        client = Client.usingChannel(channel).build()
    }

    @AfterEach
    fun stopAndDisconnect() {
        client.close()
        server.shutdown()
        application.close()
        scheduler.shutdownNow()
    }

    @Test
    fun `reach every consumer, and then let the caller cancel the subscription`() {
        val events = LinkedBlockingQueue<CTaskCreated>()
        val states = LinkedBlockingQueue<CTask>()
        val command = createTask()

        val subscription = client.asGuest().command(command) {
            observe<CTaskCreated> { e -> events += e }
            observe<CTask> { it.byId(command.id).observe { task -> states += task } }
        }

        events.poll(TIMEOUT, SECONDS)?.id shouldBe command.id
        states.poll(TIMEOUT, SECONDS)?.id shouldBe command.id
        calls shouldContainExactly listOf("Subscribe", "Activate", "Post")

        subscription.shouldNotBeNull()
        client.subscriptions().cancel(subscription) shouldBe true
        waitFor("the cancellation") { client.subscriptions().isEmpty }
    }

    @Test
    fun `let the last of the consumers cancel the subscription`() {
        val received = LinkedBlockingQueue<Subscription>()
        val remaining = AtomicInteger(2)
        val command = createTask()

        val subscription = client.asGuest().command(command) {
            fun accept(subscription: Subscription) {
                received += subscription
                if (remaining.decrementAndGet() == 0) {
                    subscription.cancel()
                }
            }
            observe<CTaskCreated> { _, _, subscription -> accept(subscription) }
            observe<CTask> {
                it.byId(command.id).observe { _, subscription -> accept(subscription) }
            }
        }

        received.poll(TIMEOUT, SECONDS) shouldBe subscription
        received.poll(TIMEOUT, SECONDS) shouldBe subscription
        waitFor("the cancellation") { client.subscriptions().isEmpty }
    }

    @Test
    fun `reach a subscription to events made before posting the command`() {
        val events = LinkedBlockingQueue<CTaskCreated>()
        val command = createTask()

        client.asGuest()
            .subscribeToEvent(CTaskCreated::class.java)
            .observe { e -> events += e }
            .post()
        client.asGuest().command(command).postAndForget()

        events.poll(TIMEOUT, SECONDS)?.id shouldBe command.id
        calls shouldContainExactly listOf("Subscribe", "Activate", "Post")
    }

    private fun createTask() = createCTask {
        id = CTaskId.generate()
        name = "A task with an observed outcome"
        author = GivenUserId.generated()
    }

    /**
     * Delays the request to activate a subscription, and only it.
     *
     * The server starts serving a call when the client half-closes it, so the interceptor
     * delays the half-close.
     * It also adds the name of each called method to [calls] when the request is sent.
     */
    private inner class SlowActivation : ClientInterceptor {

        override fun <I, O> interceptCall(
            method: MethodDescriptor<I, O>,
            options: CallOptions,
            next: Channel
        ): ClientCall<I, O> =
            object : SimpleForwardingClientCall<I, O>(next.newCall(method, options)) {
                override fun halfClose() {
                    val send = {
                        calls += method.bareMethodName.orEmpty()
                        super.halfClose()
                    }
                    if (method == SubscriptionServiceGrpc.getActivateMethod()) {
                        scheduler.schedule(send, DELAY, MILLISECONDS)
                    } else {
                        send()
                    }
                }
            }
    }

    private companion object {

        /** The delay of the activation, in milliseconds. */
        const val DELAY = 300L

        /** The number of seconds to wait for an event or an entity state. */
        const val TIMEOUT = 5L
    }
}
