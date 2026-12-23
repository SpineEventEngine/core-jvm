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

import io.grpc.ManagedChannel
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.inprocess.InProcessChannelBuilder
import io.grpc.inprocess.InProcessServerBuilder
import io.grpc.stub.StreamObserver
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.client.grpc.SubscriptionServiceGrpc
import io.spine.core.ErrorCase.REQUEST_DENIED
import io.spine.core.Responses
import io.spine.core.Status as SpineStatus
import io.spine.core.response
import io.spine.validation.NonValidated
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ActivationWaiter` should")
internal class ActivationWaiterSpec {

    private val name = InProcessServerBuilder.generateName()
    private val received = CopyOnWriteArrayList<SubscriptionUpdate>()
    private val errors = CopyOnWriteArrayList<Throwable>()
    private val completed = AtomicBoolean()
    private val confirmation = confirmationOf(Subscription.getDefaultInstance())
    private lateinit var updates: StreamObserver<SubscriptionUpdate>

    /**
     * A server that sends nothing on its own.
     */
    private val server = InProcessServerBuilder.forName(name)
        .directExecutor()
        .addService(object : SubscriptionServiceGrpc.SubscriptionServiceImplBase() {
            override fun activate(
                request: Subscription,
                responseObserver: StreamObserver<SubscriptionUpdate>
            ) {
                updates = responseObserver
            }
        })
        .build()
        .start()

    private val channel: ManagedChannel = InProcessChannelBuilder.forName(name)
        .directExecutor()
        .build()

    @AfterEach
    fun disconnect() {
        channel.shutdownNow()
        server.shutdownNow()
    }

    @Test
    fun `tell that the subscription is active if the server confirms it`() {
        val waiter = activate()

        updates.onNext(confirmation)

        waiter.await() shouldBe true
        received.shouldBeEmpty()
        errors.shouldBeEmpty()
    }

    @Test
    fun `pass the updates on, not taking them for a confirmation`() {
        val waiter = activate(Timeout.of(1, MILLISECONDS))
        val update = SubscriptionUpdate.newBuilder()
            .setEventUpdates(EventUpdates.getDefaultInstance())
            .buildPartial()

        updates.onNext(update)

        received shouldContainExactly listOf(update)
        waiter.await() shouldBe false
    }

    @Test
    fun `fail if the server answers with an error instead of the confirmation`() {
        val waiter = activate()

        updates.onNext(answerWith(Responses.errorWith(REQUEST_DENIED)))

        waiter.await() shouldBe false
        errors shouldHaveSize 1
        errors.first().message shouldContain "REQUEST_DENIED"
    }

    @Test
    fun `fail if the answer of the server has no status`() {
        val waiter = activate()

        updates.onNext(SubscriptionUpdate.getDefaultInstance())

        waiter.await() shouldBe false
        errors shouldHaveSize 1
        errors.first().message shouldContain "did not acknowledge the subscription"
    }

    @Test
    fun `report an error if the server completes the stream before confirming the activation`() {
        val waiter = activate()

        updates.onCompleted()

        waiter.await() shouldBe false
        errors shouldHaveSize 1
        errors.first().message shouldContain "ended during the activation"
    }

    @Test
    fun `report an error if the server completes the stream right after the confirmation`() {
        val waiter = activate()

        updates.onNext(confirmation)
        updates.onCompleted()

        waiter.await() shouldBe false
        errors shouldHaveSize 1
    }

    @Test
    fun `report no error if the server completes the stream of the active subscription`() {
        val waiter = activate()
        updates.onNext(confirmation)
        waiter.await() shouldBe true

        updates.onCompleted()

        errors.shouldBeEmpty()
        completed.get() shouldBe true
    }

    @Test
    fun `tell that the subscription is not active if the call fails`() {
        val waiter = activate()

        updates.onError(Status.UNAVAILABLE.asRuntimeException())

        waiter.await() shouldBe false
        errors.map { Status.fromThrowable(it).code } shouldBe listOf(Status.Code.UNAVAILABLE)
    }

    @Test
    fun `tell that the subscription is not active if the call fails after the confirmation`() {
        val waiter = activate()

        updates.onNext(confirmation)
        updates.onError(Status.UNAVAILABLE.asRuntimeException())

        waiter.await() shouldBe false
        errors shouldHaveSize 1
    }

    @Test
    fun `cancel the call that is not confirmed in time`() {
        val waiter = activate(Timeout.of(1, MILLISECONDS))

        waiter.await() shouldBe false

        errors shouldHaveSize 1
        errors.first().message shouldContain "did not confirm the activation"
    }

    @Test
    fun `cancel the call if the waiting thread is interrupted`() {
        val waiter = activate()
        Thread.currentThread().interrupt()

        val failure = shouldThrow<StatusRuntimeException> { waiter.await() }

        Thread.interrupted() shouldBe true // Also clears the flag for other tests.
        failure.status.code shouldBe Status.Code.CANCELLED
        errors shouldHaveSize 1
    }

    private fun activate(timeout: Timeout = Timeout.of(5, SECONDS)): ActivationWaiter {
        val waiter = ActivationWaiter(Recorder(), timeout)
        SubscriptionServiceGrpc.newStub(channel)
            .activate(Subscription.getDefaultInstance(), waiter)
        return waiter
    }

    private fun answerWith(status: SpineStatus): @NonValidated SubscriptionUpdate =
        SubscriptionUpdate.newBuilder()
            .setResponse(response { this.status = status })
            .buildPartial()

    private inner class Recorder : StreamObserver<SubscriptionUpdate> {

        override fun onNext(value: SubscriptionUpdate) {
            received += value
        }

        override fun onError(t: Throwable) {
            errors += t
        }

        override fun onCompleted() = completed.set(true)
    }
}
