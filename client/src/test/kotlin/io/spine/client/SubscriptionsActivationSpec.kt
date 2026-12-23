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

import io.grpc.Context
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.test.client.ClProjectCreated
import io.spine.test.client.TestEntity
import io.spine.test.client.TestEntityId
import io.spine.test.client.testEntityId
import io.spine.test.commands.cmdCreateProject
import io.spine.testing.logging.mute.MuteLogging
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@MuteLogging
@DisplayName("`Subscriptions` should")
internal class SubscriptionsActivationSpec {

    @Test
    fun `have the subscription when its first update comes during the activation`() {
        val known = CopyOnWriteArrayList<Boolean>()
        val entity = testEntityId { value = 1 }
        lateinit var server: StubSubscriptionServer
        server = StubSubscriptionServer { updates ->
            updates.onNext(entityUpdatesOf(noLongerMatching(entity)))
        }

        server.use {
            it.client.asGuest().subscribe {
                state<TestEntity> { target ->
                    target.observe { }
                        .whenNoLongerMatching(TestEntityId::class.java) {
                            known += !server.client.subscriptions().isEmpty
                        }
                }
            }
        }

        known shouldContainExactly listOf(true)
    }

    @Test
    fun `discard the subscription if the thread is interrupted during the activation`() {
        StubSubscriptionServer(confirmsActivation = false) {
            Thread.currentThread().interrupt()
        }.use { server ->
            shouldThrow<StatusRuntimeException> {
                server.client.asGuest()
                    .subscribeTo(TestEntity::class.java)
                    .observe { }
                    .onStreamingError { }
                    .post()
            }

            Thread.interrupted() shouldBe true // Also clears the flag for other tests.
            server.client.subscriptions().isEmpty shouldBe true
            server.cancelled shouldContainExactly server.subscribed
        }
    }

    @Test
    fun `discard the subscription if its activation fails`() {
        StubSubscriptionServer(confirmsActivation = false) { updates ->
            updates.onError(Status.UNAVAILABLE.asRuntimeException())
        }.use { server ->
            val subscription = server.client.subscribeToEntity()

            server.subscribed shouldContainExactly listOf(subscription)
            server.client.subscriptions().isEmpty shouldBe true
            server.cancelled shouldContainExactly listOf(subscription)
        }
    }

    @Test
    fun `not cancel the subscription again if it is cancelled during the activation`() {
        serverCancellingOnActivation().use {
            val subscription = it.client.subscribeToEntity()

            it.cancelled shouldContainExactly listOf(subscription)
            it.client.subscriptions().isEmpty shouldBe true
        }
    }

    @Test
    fun `not cancel the subscription to the outcome again if it is cancelled`() {
        serverCancellingOnActivation().use {
            val subscription = it.client.asGuest()
                .command(cmdCreateProject { id = "cancelled-during-activation" })
                .observe(ClProjectCreated::class.java) { }
                .onStreamingError { }
                .post()

            subscription shouldBe null
            it.cancelled shouldContainExactly it.subscribed
        }
    }

    /**
     * Creates a server with a client that cancels each subscription during its activation.
     * The server ends the activation, but does not answer the cancellation.
     *
     * The client works outside of the gRPC context of the activation. Otherwise, the end of
     * the activation would abort the cancellation.
     */
    private fun serverCancellingOnActivation(): StubSubscriptionServer {
        lateinit var server: StubSubscriptionServer
        server = StubSubscriptionServer(
            confirmsActivation = false,
            answerCancellation = { /* Keep the request pending. */ }
        ) { updates ->
            Context.ROOT.run { server.client.subscriptions().cancelAll() }
            updates.onCompleted()
        }
        return server
    }

    private fun Client.subscribeToEntity(): Subscription =
        asGuest()
            .subscribeTo(TestEntity::class.java)
            .observe { _: TestEntity -> }
            .onStreamingError { }
            .post()
}
