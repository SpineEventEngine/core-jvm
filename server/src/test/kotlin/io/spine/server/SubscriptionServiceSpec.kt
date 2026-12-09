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

import com.google.protobuf.Message
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.optional.shouldBeEmpty
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.EntityState
import io.spine.base.Identifier.newUuid
import io.spine.client.Subscription
import io.spine.client.SubscriptionId
import io.spine.client.SubscriptionUpdate
import io.spine.client.Targets
import io.spine.client.Topic
import io.spine.client.TopicFactory
import io.spine.core.ErrorCase
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.ErrorCase.INVALID_REQUEST
import io.spine.core.ErrorCase.UNSUPPORTED_REQUEST
import io.spine.core.Response
import io.spine.grpc.MemoizingObserver
import io.spine.grpc.StreamObservers.errorCaseOf
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.protobuf.unpack
import io.spine.server.BoundedContextBuilder.Companion.assumingTests
import io.spine.server.Given.AggProjectCreatedReactor
import io.spine.server.Given.CommandMessage.createProject
import io.spine.server.Given.CommandMessage.sendReport
import io.spine.server.Given.ProjectAggregateRepository
import io.spine.server.Given.ReportSender
import io.spine.server.app.DefaultLog
import io.spine.server.given.LogRecorder
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.ProjectId
import io.spine.test.aggregate.event.AggOwnerNotified
import io.spine.test.aggregate.event.AggProjectCreated
import io.spine.test.aggregate.event.AggTaskAdded
import io.spine.test.commandservice.customer.Customer
import io.spine.test.projection.BankAccount
import io.spine.test.subscriptionservice.event.ReportSent
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.testApplication
import java.util.Optional
import java.util.logging.Level
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`SubscriptionService` should")
internal class SubscriptionServiceSpec {

    private val requestFactory = TestActorRequestFactory(SubscriptionServiceSpec::class.java)

    private lateinit var application: Application
    private lateinit var context: BoundedContext
    private lateinit var subscriptionService: SubscriptionService

    /** The observer for creating a subscription. */
    private val observer = MemoizingObserver<Subscription>()

    /** The observer for activating a subscription. */
    private val activationObserver = MemoizingObserver<SubscriptionUpdate>()

    /** The observer for cancelling a subscription. */
    private val cancellationObserver = MemoizingObserver<Response>()

    @BeforeEach
    fun createService() {
        application = testApplication {
            add(
                assumingTests()
                    .add(ProjectAggregateRepository())
                    .addEventDispatcher(AggProjectCreatedReactor())
                    .addCommandDispatcher(ReportSender())
            )
            add(assumingTests(newUuid()))
            add(assumingTests(newUuid()))
        }
        context = application.contexts()[0]
        subscriptionService = SubscriptionService.of(application)
    }

    @AfterEach
    fun closeApplication() {
        application.close()
    }

    private fun topic(): TopicFactory = requestFactory.topic()

    private fun newTopic(): Topic = topic().forTarget(Targets.allOf(AggProject::class.java))

    /**
     * Creates a topic on the type that is not available in the Bounded Context used
     * in these tests.
     */
    private fun invalidTopic(): Topic = topic().allOf(Customer::class.java)

    /**
     * Creates a subscription with the entity state `Customer`, which is not present
     * in the context under the test.
     */
    private fun invalidSubscription(): Subscription {
        val id = SubscriptionId.newBuilder()
            .setValue(newUuid())
            .build()
        return Subscription.newBuilder()
            .setId(id)
            .setTopic(invalidTopic())
            .build()
    }

    @Nested inner class
    `subscribe to` {

        @Test
        fun `entity updates`() {
            checkSubscribesTo(AggProject::class.java)
        }

        @Test
        fun events() {
            checkSubscribesTo(AggProjectCreated::class.java)
        }

        @Test
        @MuteLogging
        fun `events from abstract reactors`() {
            val subscription = checkSubscribesTo(AggOwnerNotified::class.java)
            val observer = memoizingObserver<SubscriptionUpdate>()
            subscriptionService.activate(subscription, observer)
            val command = TestActorRequestFactory(SubscriptionServiceSpec::class.java)
                .createCommand(createProject(ProjectId.generate()))
            context.commandBus()
                .post(command, noOpObserver())

            val events = observer.firstResponse().eventUpdates
            events.eventList shouldHaveSize 1
            events.getEvent(0).enclosedMessage().shouldBeInstanceOf<AggOwnerNotified>()
        }

        @Test
        @MuteLogging
        fun `events from standalone command handlers`() {
            val subscription = checkSubscribesTo(ReportSent::class.java)
            val observer = memoizingObserver<SubscriptionUpdate>()
            subscriptionService.activate(subscription, observer)
            val command = TestActorRequestFactory(SubscriptionServiceSpec::class.java)
                .createCommand(sendReport())
            context.commandBus()
                .post(command, noOpObserver())

            val events = observer.firstResponse().eventUpdates
            events.eventList shouldHaveSize 1
            events.getEvent(0).enclosedMessage().shouldBeInstanceOf<ReportSent>()
        }

        private fun checkSubscribesTo(type: Class<out Message>): Subscription {
            val target = Targets.allOf(type)
            val topic = topic().forTarget(target)
            subscriptionService.subscribe(topic, observer)

            val response = observer.firstResponse()
            response.shouldNotBeNull()
            response.isInitialized.shouldBeTrue()
            response.topic.getTarget(0).type shouldBe target.type
            observer.error.shouldBeNull()
            observer.isCompleted.shouldBeTrue()
            return response
        }
    }

    @Test
    fun `select proper 'BoundedContext' by the type of the requested entity state`() {
        val target = Targets.allOf(AggProject::class.java)
        val result = subscriptionService.findContextOf(target)
        result.shouldBePresent().name() shouldBe context.name()
    }

    /**
     * Checks that no single context is selected for the events that the context declares.
     *
     * Every context whose tenancy fits a topic serves the events of its type.
     */
    @Nested inner class
    `select no single 'BoundedContext' by the type of the requested` {

        @Test
        fun `events emitted by one of the bounded context entities`() {
            assertNoContextFound(AggTaskAdded::class.java)
        }

        @Test
        fun `events emitted by a standalone event reactor`() {
            assertNoContextFound(AggOwnerNotified::class.java)
        }

        @Test
        fun `events emitted by a standalone command handler`() {
            assertNoContextFound(ReportSent::class.java)
        }

        private fun assertNoContextFound(targetType: Class<out Message>) {
            val target = Targets.allOf(targetType)
            subscriptionService.findContextOf(target).shouldBeEmpty()
        }
    }

    @Test
    fun `activate subscription`() {
        val topic = newTopic()
        // Subscribe to the topic.
        subscriptionService.subscribe(topic, observer)
        verifyState(observer, completed = true)

        // Activate subscription.
        subscriptionService.activate(observer.firstResponse(), activationObserver)

        // Generate the update and get the ID of the updated entity.
        val entityId = updateEntity()

        // `isCompleted` set to false since we don't expect
        // `activationObserver::onCompleted` to be called.
        verifyState(activationObserver, completed = false)

        val actual = memoizedEntity<AggProject>(activationObserver)
        actual.id shouldBe entityId
    }

    private fun updateEntity(): ProjectId {
        val projectId = ProjectId.newBuilder()
            .setUuid("some-id")
            .build()
        val command = requestFactory.createCommand(createProject(projectId))
        context.commandBus()
            .post(command, noOpObserver())
        return projectId
    }

    @Test
    @MuteLogging
    fun `answer 'UNSUPPORTED_REQUEST' when activating non-existent subscription`() {
        subscriptionService.activate(invalidSubscription(), activationObserver)
        activationObserver.responses().shouldBeEmpty()
        activationObserver.isCompleted.shouldBeFalse()
        assertErrorCase(activationObserver, UNSUPPORTED_REQUEST)
    }

    @Test
    fun `cancel subscription`() {
        val topic = newTopic()

        // Subscribe.
        subscriptionService.subscribe(topic, observer)

        // Activate subscription.
        subscriptionService.activate(observer.firstResponse(), activationObserver)

        // Cancel subscription.
        subscriptionService.cancel(observer.firstResponse(), cancellationObserver)

        // Post update to Stand.
        updateEntity()

        // The update must not be handled by the observer, whose stream the cancellation completes.
        activationObserver.responses().shouldBeEmpty()
        activationObserver.isCompleted.shouldBeTrue()
    }

    @Nested
    @MuteLogging
    inner class
    `when cancelling non-existent subscription` {

        private lateinit var log: LogRecorder

        @BeforeEach
        fun cancelSubscription() {
            val invalidSubscription = invalidSubscription()

            // Start recording here to minimize the trapped output.
            log = LogRecorder(DefaultLog::class.java, Level.WARNING)

            subscriptionService.cancel(invalidSubscription, cancellationObserver)
        }

        @AfterEach
        fun closeLog() {
            log.close()
        }

        @Test
        fun `answer 'UNSUPPORTED_REQUEST'`() {
            cancellationObserver.isCompleted.shouldBeFalse()
            cancellationObserver.responses().shouldBeEmpty()
            assertErrorCase(cancellationObserver, UNSUPPORTED_REQUEST)
        }

        @Test
        fun `log warning`() {
            log.levels shouldContain Level.WARNING
        }
    }

    @Nested inner class
    `handle exceptions and call observer error callback for` {

        @Test
        @MuteLogging
        fun `subscription process`() {
            // The type of a missing request cannot be read.
            subscriptionService.subscribe(null, observer)
            observer.responses().shouldBeEmpty()
            observer.isCompleted.shouldBeFalse()
            assertErrorCase(observer, INVALID_REQUEST)
        }

        @Test
        @MuteLogging
        fun `activation process`() {
            // The type of a missing request cannot be read.
            subscriptionService.activate(null, activationObserver)
            activationObserver.responses().shouldBeEmpty()
            activationObserver.isCompleted.shouldBeFalse()
            assertErrorCase(activationObserver, INVALID_REQUEST)
        }

        @Test
        @MuteLogging
        fun `cancellation process`() {
            subscriptionService.subscribe(newTopic(), observer)

            val rejectionMessage = "Execution breaking exception"
            val faultyObserver = object : MemoizingObserver<Response>() {
                override fun onNext(value: Response) {
                    super.onNext(value)
                    throw IllegalStateException(rejectionMessage)
                }
            }
            subscriptionService.cancel(observer.firstResponse(), faultyObserver)
            faultyObserver.firstResponse().shouldNotBeNull()
            faultyObserver.isCompleted.shouldBeFalse()
            assertErrorCase(faultyObserver, INTERNAL_ERROR)
        }
    }

    @Nested
    @MuteLogging
    inner class
    `reject calls for subscriptions on internal messages when` {

        private fun topicOnInternal(): Topic =
            topic().forTarget(Targets.allOf(BankAccount::class.java))

        @Test
        fun subscribing() {
            subscriptionService.subscribe(topicOnInternal(), observer)

            observer.responses().shouldBeEmpty()
            observer.isCompleted.shouldBeFalse()
            assertErrorCase(observer, UNSUPPORTED_REQUEST)
        }

        @Test
        fun activating() {
            subscriptionService.activate(forgedSubscription(), activationObserver)

            activationObserver.responses().shouldBeEmpty()
            activationObserver.isCompleted.shouldBeFalse()
            assertErrorCase(activationObserver, UNSUPPORTED_REQUEST)
        }

        @Test
        fun cancelling() {
            subscriptionService.cancel(forgedSubscription(), cancellationObserver)

            cancellationObserver.responses().shouldBeEmpty()
            cancellationObserver.isCompleted.shouldBeFalse()
            assertErrorCase(cancellationObserver, UNSUPPORTED_REQUEST)
        }

        /**
         * Creates a subscription on a valid topic and then substitutes a topic
         * on an internal type.
         */
        private fun forgedSubscription(): Subscription {
            subscriptionService.subscribe(newTopic(), observer)
            val subscription = observer.firstResponse()

            // Substitute another topic for existing subscription.
            return subscription.toBuilder()
                .setTopic(topicOnInternal())
                .build()
        }
    }

    private companion object {

        inline fun <reified T : EntityState<*>> memoizedEntity(
            observer: MemoizingObserver<SubscriptionUpdate>
        ): T {
            val entityUpdates = observer.firstResponse().entityUpdates
            entityUpdates.updateCount shouldBe 1
            return entityUpdates.getUpdate(0).state.unpack<T>()
        }

        fun <T : Any> verifyState(observer: MemoizingObserver<T>, completed: Boolean) {
            observer.firstResponse().shouldNotBeNull()
            observer.error.shouldBeNull()
            observer.isCompleted shouldBe completed
        }

        fun assertErrorCase(observer: MemoizingObserver<*>, expected: ErrorCase) {
            val error = observer.error.shouldNotBeNull()
            errorCaseOf(error) shouldBe Optional.of(expected)
        }
    }
}
