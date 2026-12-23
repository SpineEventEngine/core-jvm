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

import io.grpc.Status
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.SubscriptionUpdate.UpdateCase.EVENT_UPDATES
import io.spine.client.SubscriptionUpdate.UpdateCase.UPDATE_NOT_SET
import io.spine.core.Responses
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.given.SubscriptionServer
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

    @AfterEach
    fun closeServer() = server.close()

    @Test
    fun `before any update, and only once`() {
        val stream = server.activate(server.subscribe(UserLoggedIn::class.java))

        stream.confirmations shouldBe 1
        stream.updates.shouldBeEmpty()

        server.logIn()

        stream.updates shouldHaveSize 1
        stream.confirmations shouldBe 1
    }

    @Test
    fun `with the 'OK' response and the subscription`() {
        val subscription = server.subscribe(UserLoggedIn::class.java)
        val observer = memoizingObserver<SubscriptionUpdate>()

        server.directService.activate(subscription, observer)

        val confirmation = observer.firstResponse()
        confirmation.updateCase shouldBe UPDATE_NOT_SET
        confirmation.subscription shouldBe subscription
        confirmation.response shouldBe Responses.ok()
    }

    @Test
    fun `unless the activation fails`() {
        val subscription = server.subscribe(UserLoggedIn::class.java)
        server.cancel(subscription)

        val stream = server.activate(subscription)

        val error = stream.error.shouldNotBeNull()
        Status.fromThrowable(error).isOk shouldBe false
        stream.confirmations shouldBe 0
    }

    @Test
    fun `only when it is active in every context`() {
        val subscription = server.subscribe(CTaskCreated::class.java, UserLoggedIn::class.java)
        emitDuringActivation(subscription)
        val observer = memoizingObserver<SubscriptionUpdate>()

        server.directService.activate(subscription, observer)

        observer.responses().map { it.updateCase } shouldBe listOf(EVENT_UPDATES, UPDATE_NOT_SET)
    }

    /**
     * Makes the context of tasks emit an event when the subscription is activated there, but not
     * in the context of users yet.
     *
     * The contexts activate a subscription in the order of their names: tasks, then users.
     * The context of users tells the callback that was activated before about the new one, and
     * this callback causes the event.
     */
    private fun emitDuringActivation(subscription: Subscription) {
        val displaced = object : SubscriptionCallback {
            override fun accept(update: SubscriptionUpdate) = Unit
            override fun onCancelled() = server.createTask()
        }
        server.users.stand().activate(subscription, displaced, noOpObserver())
    }
}
