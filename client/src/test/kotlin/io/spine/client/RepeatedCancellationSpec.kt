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
import io.grpc.stub.StreamObserver
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.spine.core.Response
import io.spine.test.client.TestEntity
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Subscriptions` asked to cancel a subscription again should")
internal class RepeatedCancellationSpec {

    /** The requests to cancel a subscription that the server has not answered yet. */
    private val requests = CopyOnWriteArrayList<StreamObserver<Response>>()

    /** Opens when the client gets the first error. */
    private val failed = CountDownLatch(1)

    private val server = StubSubscriptionServer(
        answerCancellation = { requests += it },
        configureClient = { onStreamingError { failed.countDown() } }
    ) { /* Keep the stream of updates open. */ }

    private val client = server.client
    private val subscriptions = client.subscriptions()

    @AfterEach
    fun stopServer() = server.close()

    @Test
    fun `send no request while the server handles the previous one`() {
        val subscription = subscribe()

        subscriptions.cancel(subscription) shouldBe true
        subscriptions.cancel(subscription) shouldBe false
        subscriptions.cancelAll()

        awaitRequests(1)
        subscriptions.contains(subscription) shouldBe true
        requests shouldHaveSize 1
    }

    @Test
    fun `send no request if the subscription is cancelled`() {
        val subscription = subscribe()
        subscriptions.cancel(subscription)
        awaitRequests(1)

        confirmCancellation(requests.first())
        waitUntil { subscriptions.isEmpty }

        subscriptions.cancel(subscription) shouldBe false
        requests shouldHaveSize 1
    }

    @Test
    fun `send another request if the previous one failed`() {
        val subscription = subscribe()
        subscriptions.cancel(subscription)
        awaitRequests(1)

        requests.first().onError(Status.UNAVAILABLE.asRuntimeException())
        failed.await(TIMEOUT, SECONDS) shouldBe true

        subscriptions.cancel(subscription) shouldBe true
        awaitRequests(2)
    }

    @Test
    fun `recognize the subscription cancelled by the Kotlin extension`() {
        val subscription = subscribe()

        context(client) {
            subscription.cancel() shouldBe true
            subscription.cancel() shouldBe false
        }

        subscriptions.cancel(subscription) shouldBe false
    }

    private fun subscribe(): Subscription =
        client.asGuest()
            .subscribeTo(TestEntity::class.java)
            .observe { _: TestEntity -> }
            .post()

    private fun awaitRequests(count: Int) = waitUntil { requests.size == count }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + SECONDS.toNanos(TIMEOUT)
        while (!condition() && System.nanoTime() < deadline) {
            Thread.sleep(POLL_MILLIS)
        }
        condition() shouldBe true
    }

    private companion object {

        /** The number of seconds to wait for the client or the server. */
        const val TIMEOUT = 5L

        /** The number of milliseconds between the checks of a condition. */
        const val POLL_MILLIS = 5L
    }
}
