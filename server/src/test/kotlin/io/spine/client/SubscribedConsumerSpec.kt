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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.server.BoundedContextBuilder
import io.spine.test.client.ClientTestContext.tasks
import io.spine.test.client.tasks.CTask
import io.spine.test.client.tasks.CTaskId
import io.spine.test.client.tasks.command.createCTask
import io.spine.test.client.tasks.event.CTaskCreated
import io.spine.testing.core.given.GivenUserId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("A consumer that accepts the subscription should")
internal class SubscribedConsumerSpec : AbstractClientTest() {

    private val received = mutableListOf<Subscription>()

    override fun contexts(): List<BoundedContextBuilder> = listOf(tasks())

    @Test
    fun `get the subscription that posting the command returns`() {
        val command = createTask()

        val subscription = client().asGuest().command(command) {
            observe<CTaskCreated> { event, subscription ->
                event.id shouldBe command.id
                received += subscription
            }
            observe<CTask> {
                it.byId(command.id).observe { _, subscription -> received += subscription }
            }
        }

        received shouldContainExactly listOf(subscription, subscription)
    }

    @Test
    fun `cancel the subscription when the whole outcome has come`() {
        val events = mutableListOf<CTaskCreated>()
        val states = mutableListOf<CTask>()
        val command = createTask()

        client().asGuest().command(command) {
            fun cancelIfDone(subscription: Subscription) {
                if (events.isNotEmpty() && states.isNotEmpty()) {
                    subscription.cancel()
                }
            }
            observe<CTaskCreated> { event, subscription ->
                events += event
                cancelIfDone(subscription)
            }
            observe<CTask> {
                it.byId(command.id).observe { task, subscription ->
                    states += task
                    cancelIfDone(subscription)
                }
            }
        }

        events shouldHaveSize 1
        states shouldHaveSize 1
        client().subscriptions().isEmpty shouldBe true
    }

    @Test
    fun `get the subscription to several targets`() {
        val subscription = client().asGuest().subscribe {
            event<CTaskCreated> {
                it.observe { _, subscription ->
                    received += subscription
                    subscription.cancel()
                }
            }
            state<CTask> { it.observe { _: CTask -> } }
        }
        postAndForget()
        postAndForget()

        received shouldContainExactly listOf(subscription)
    }

    @Test
    fun `get the subscription to events`() {
        val subscription = client().asGuest()
            .subscribeToEvent(CTaskCreated::class.java)
            .observe { _, subscription -> received += subscription }
            .post()
        postAndForget()

        received shouldContainExactly listOf(subscription)
    }

    @Test
    fun `get the subscription to entity states`() {
        val subscription = client().asGuest()
            .subscribeTo(CTask::class.java)
            .observe { _, subscription -> received += subscription }
            .post()
        postAndForget()

        received shouldContainExactly listOf(subscription)
    }

    @Test
    fun `get its own subscription for each post of one request`() {
        val request = client().asGuest()
            .subscribeToEvent(CTaskCreated::class.java)
            .observe { _, subscription -> received += subscription }
        val first = request.post()
        val second = request.post()
        postAndForget()

        first shouldNotBe second
        received.toSet() shouldBe setOf(first, second)
        received shouldHaveSize 2
    }

    @Test
    fun `get an event once if added twice`() {
        val consumer = SubscribedEventConsumer<CTaskCreated> { _, subscription ->
            received += subscription
        }

        client().asGuest().command(createTask()) {
            observe<CTaskCreated>(consumer)
            observe<CTaskCreated>(consumer)
        }

        received shouldHaveSize 1
    }

    @Test
    fun `get an entity state once if added twice`() {
        val consumer = SubscribedStateConsumer<CTask> { _, subscription ->
            received += subscription
        }

        client().asGuest().subscribe {
            state<CTask> { it.observe(consumer).observe(consumer) }
        }
        postAndForget()

        received shouldHaveSize 1
    }

    @Test
    fun `have its errors handled as those of other consumers`() {
        val failure = IllegalStateException("The consumer failed.")
        val errors = mutableListOf<Throwable>()

        client().asGuest().command(createTask()) {
            observe<CTaskCreated> { _, _ -> throw failure }
            observe<CTaskCreated> { _, subscription -> received += subscription }
            onConsumingError { _, error -> errors += error }
        }

        errors shouldContainExactly listOf(failure)
        received shouldHaveSize 1
    }

    @Test
    fun `get nothing after the caller cancels the subscription`() {
        val subscription = client().asGuest()
            .subscribeToEvent(CTaskCreated::class.java)
            .observe { _, subscription -> received += subscription }
            .post()

        context(client()) { subscription.cancel() shouldBe true }
        postAndForget()

        received.shouldBeEmpty()
    }

    private fun postAndForget() = client().asGuest().command(createTask()).postAndForget()

    private fun createTask() = createCTask {
        id = CTaskId.generate()
        name = "A task with a subscribed consumer"
        author = GivenUserId.generated()
    }
}
