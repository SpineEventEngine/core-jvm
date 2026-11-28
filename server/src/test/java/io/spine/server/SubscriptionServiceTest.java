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

package io.spine.server;

import com.google.common.truth.extensions.proto.ProtoTruth;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Message;
import io.spine.base.EntityState;
import io.spine.client.Subscription;
import io.spine.client.SubscriptionId;
import io.spine.client.SubscriptionUpdate;
import io.spine.client.Targets;
import io.spine.client.Topic;
import io.spine.client.TopicFactory;
import io.spine.core.ErrorCase;
import io.spine.core.Response;
import io.spine.grpc.MemoizingObserver;
import io.spine.grpc.StreamObservers;
import io.spine.server.Given.AggProjectCreatedReactor;
import io.spine.server.Given.ProjectAggregateRepository;
import io.spine.server.Given.ReportSender;
import io.spine.server.app.DefaultLog;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.event.AggOwnerNotified;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggTaskAdded;
import io.spine.test.commandservice.customer.Customer;
import io.spine.test.projection.BankAccount;
import io.spine.test.subscriptionservice.event.ReportSent;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.logging.LoggingTest;
import io.spine.testing.logging.mute.MuteLogging;
import io.spine.testing.server.TestApplications;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.logging.Level;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.core.ErrorCase.INTERNAL_ERROR;
import static io.spine.core.ErrorCase.INVALID_REQUEST;
import static io.spine.core.ErrorCase.UNSUPPORTED_REQUEST;
import static io.spine.grpc.StreamObservers.errorCaseOf;
import static io.spine.grpc.StreamObservers.noOpObserver;
import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.server.Given.CommandMessage.createProject;
import static io.spine.server.Given.CommandMessage.sendReport;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`SubscriptionService` should")
class SubscriptionServiceTest {

    private final TestActorRequestFactory requestFactory =
            new TestActorRequestFactory(SubscriptionServiceTest.class);

    private Application application;
    private BoundedContext context;
    private SubscriptionService subscriptionService;

    /** The observer for creating a subscription. */
    private MemoizingObserver<Subscription> observer;

    /** The observer for activating a subscription. */
    private MemoizingObserver<SubscriptionUpdate> activationObserver;

    /** The observer for cancelling a subscription. */
    private MemoizingObserver<Response> cancellationObserver;

    @BeforeEach
    void setUp() {
        var builder = BoundedContextBuilder
                .assumingTests()
                .add(new ProjectAggregateRepository())
                .addEventDispatcher(new AggProjectCreatedReactor())
                .addCommandDispatcher(new ReportSender());
        application = TestApplications.newBuilder()
                .add(builder)
                .add(BoundedContextBuilder.assumingTests(newUuid()))
                .add(BoundedContextBuilder.assumingTests(newUuid()))
                .build();
        context = application.contexts().get(0);
        subscriptionService = SubscriptionService.of(application);
        observer = new MemoizingObserver<>();
        activationObserver = new MemoizingObserver<>();
        cancellationObserver = new MemoizingObserver<>();
    }

    @AfterEach
    void tearDown() {
        application.close();
    }

    /*
     * Subscription tests
     * ------------------
     */

    private TopicFactory topic() {
        return requestFactory.topic();
    }

    private Topic newTopic() {
        return topic().forTarget(Targets.allOf(AggProject.class));
    }

    /**
     * Creates a topic on the type that is not available in the Bounded Context used
     * in these tests.
     */
    private Topic invalidTopic() {
        return topic().allOf(Customer.class);
    }

    /**
     * Creates a subscription with the entity state {@code Customer}, which is not present
     * in the context under the test.
     */
    private Subscription invalidSubscription() {
        var invalidTopic = invalidTopic();
        var id = SubscriptionId.newBuilder()
                .setValue(newUuid())
                .build();
        return Subscription
                .newBuilder()
                .setId(id)
                .setTopic(invalidTopic)
                .build();
    }

    @Nested
    @DisplayName("subscribe to")
    class SubscribeTo {

        @Test
        @DisplayName("entity updates")
        void entityTopic() {
            checkSubscribesTo(AggProject.class);
        }

        @Test
        @DisplayName("events")
        void eventTopic() {
            checkSubscribesTo(AggProjectCreated.class);
        }

        @Test
        @DisplayName("events from abstract reactors")
        @MuteLogging
        void eventsFromReactors() {
            var subscription = checkSubscribesTo(AggOwnerNotified.class);
            MemoizingObserver<SubscriptionUpdate> observer = StreamObservers.memoizingObserver();
            subscriptionService.activate(subscription, observer);
            var projectId = ProjectId.generate();
            var command = new TestActorRequestFactory(SubscriptionServiceTest.class)
                    .createCommand(createProject(projectId));
            context.commandBus()
                   .post(command, noOpObserver());
            var events = observer.firstResponse().getEventUpdates();
            assertThat(events.getEventList())
                    .hasSize(1);
            var event = events.getEvent(0);
            assertThat(event.enclosedMessage())
                    .isInstanceOf(AggOwnerNotified.class);
        }

        @Test
        @DisplayName("events from standalone command handlers")
        @MuteLogging
        void eventsFromCommandHandlers() {
            var subscription = checkSubscribesTo(ReportSent.class);
            MemoizingObserver<SubscriptionUpdate> observer = StreamObservers.memoizingObserver();
            subscriptionService.activate(subscription, observer);
            var command = new TestActorRequestFactory(SubscriptionServiceTest.class)
                    .createCommand(sendReport());
            context.commandBus()
                   .post(command, noOpObserver());
            var events = observer.firstResponse().getEventUpdates();
            assertThat(events.getEventList())
                    .hasSize(1);
            var event = events.getEvent(0);
            assertThat(event.enclosedMessage())
                    .isInstanceOf(ReportSent.class);
        }

        @CanIgnoreReturnValue
        private Subscription checkSubscribesTo(Class<? extends Message> aClass) {
            var target = Targets.allOf(aClass);
            var topic = topic().forTarget(target);
            subscriptionService.subscribe(topic, observer);

            var response = observer.firstResponse();
            var assertResponse = ProtoTruth.assertThat(response);
            assertResponse.isNotNull();
            assertResponse.hasAllRequiredFields();
            assertThat(response.getTopic()
                               .getTarget(0)
                               .getType())
                    .isEqualTo(target.getType());
            assertThat(observer.getError())
                    .isNull();
            assertThat(observer.isCompleted())
                    .isTrue();
            return response;
        }
    }

    @Test
    @DisplayName("select proper `BoundedContext` by the type of the requested entity state")
    void pickContextByEntityType() {
        var target = Targets.allOf(AggProject.class);
        var result = subscriptionService.findContextOf(target);
        assertThat(result).isPresent();
        var actual = result.get();
        assertThat(actual.name())
                .isEqualTo(context.name());
    }

    /**
     * Checks that no single context is selected for the events that the context declares.
     *
     * <p>Every context whose tenancy fits a topic serves the events of its type.
     */
    @Nested
    @DisplayName("select no single `BoundedContext` by the type of the requested ")
    class PickNoContextBy {

        @Test
        @DisplayName("events emitted by one of the bounded context entities")
        void eventsFromEntity() {
            assertNoContextFound(AggTaskAdded.class);
        }

        @Test
        @DisplayName("events emitted by a standalone event reactor")
        void eventsFromEventReactor() {
            assertNoContextFound(AggOwnerNotified.class);
        }

        @Test
        @DisplayName("events emitted by a standalone command handler")
        void eventsFromCommandHandler() {
            assertNoContextFound(ReportSent.class);
        }

        private void assertNoContextFound(Class<? extends Message> targetType) {
            var target = Targets.allOf(targetType);
            var result = subscriptionService.findContextOf(target);
            assertThat(result).isEmpty();
        }
    }

    @Test
    @DisplayName("activate subscription")
    void activateSubscription() {
        var topic = newTopic();
        // Subscribe to the topic.
        subscriptionService.subscribe(topic, observer);
        verifyState(observer, true);

        // Activate subscription.
        subscriptionService.activate(observer.firstResponse(), activationObserver);

        // Generate the update and get the ID of the updated entity.
        var entityId = updateEntity();

        // `isCompleted` set to false since we don't expect
        // `activationObserver::onCompleted` to be called.
        verifyState(activationObserver, false);

        EntityState<?> actual = memoizedEntity(activationObserver, AggProject.class);
        var expected = toExpected(entityId);
        ProtoTruth.assertThat(actual)
                  .comparingExpectedFieldsOnly()
                  .isEqualTo(expected);
    }

    @CanIgnoreReturnValue
    private ProjectId updateEntity() {
        var projectId = ProjectId.newBuilder()
                .setUuid("some-id")
                .build();
        var cmd = createProject(projectId);
        var command = requestFactory.createCommand(cmd);
        context.commandBus()
               .post(command, noOpObserver());
        return projectId;
    }

    private static EntityState<?> toExpected(ProjectId entityId) {
        return AggProject.newBuilder()
                .setId(entityId)
                .build();
    }

    private static <T extends EntityState<?>>
    T memoizedEntity(MemoizingObserver<SubscriptionUpdate> observer, Class<T> stateType) {
        var update = observer.firstResponse();
        var entityUpdates = update.getEntityUpdates();
        assertThat(entityUpdates.getUpdateCount()).isEqualTo(1);

        var stateUpdate = entityUpdates.getUpdate(0);
        return unpack(stateUpdate.getState(), stateType);
    }

    private static <T> void verifyState(MemoizingObserver<T> observer, boolean completed) {
        assertThat(observer.firstResponse()).isNotNull();
        assertThat(observer.getError()).isNull();
        assertThat(observer.isCompleted()).isEqualTo(completed);
    }

    @Test
    @MuteLogging
    @DisplayName("answer `UNSUPPORTED_REQUEST` when activating non-existent subscription")
    void failOnActivatingNonExistent() {
        var invalidSubscription = invalidSubscription();
        subscriptionService.activate(invalidSubscription, activationObserver);
        assertThat(activationObserver.responses())
                .isEmpty();
        assertThat(activationObserver.isCompleted())
                .isFalse();
        assertErrorCase(activationObserver, UNSUPPORTED_REQUEST);
    }

    @Test
    @DisplayName("cancel subscription")
    void cancelSubscription() {
        var topic = newTopic();

        // Subscribe.
        subscriptionService.subscribe(topic, observer);

        // Activate subscription.
        subscriptionService.activate(observer.firstResponse(), activationObserver);

        // Cancel subscription.
        subscriptionService.cancel(observer.firstResponse(), cancellationObserver);

        // Post update to Stand.
        updateEntity();

        // The update must not be handled by the observer, whose stream the cancellation completes.
        assertThat(activationObserver.responses()).isEmpty();
        assertThat(activationObserver.isCompleted()).isTrue();
    }

    @Nested
    @DisplayName("when cancelling non-existent subscription")
    class WarnOnCancelling extends LoggingTest {

        WarnOnCancelling() {
            super(DefaultLog.class, Level.WARNING);
        }

        @BeforeEach
        void cancelSubscription() {
            var invalidSubscription = invalidSubscription();

            // Hook the log here to minimize the trapped output.
            interceptLogging();

            subscriptionService.cancel(invalidSubscription, cancellationObserver);
        }

        @AfterEach
        void tearDown() {
            restoreLogging();
        }

        @Test
        @DisplayName("answer `UNSUPPORTED_REQUEST`")
        void unsupported() {
            assertThat(cancellationObserver.isCompleted()).isFalse();
            assertThat(cancellationObserver.responses()).isEmpty();
            assertErrorCase(cancellationObserver, UNSUPPORTED_REQUEST);
        }

        @Test
        @DisplayName("log warning")
        void nonExistingSubscription() {
            assertLog().record()
                       .hasLevelThat()
                       .isEqualTo(level());
        }
    }

    @Nested
    @DisplayName("handle exceptions and call observer error callback for")
    class HandleExceptionsOf {

        @Test
        @MuteLogging
        @DisplayName("subscription process")
        void subscription() {
            // The type of a missing request cannot be read.
            subscriptionService.subscribe(null, observer);
            assertThat(observer.responses()).isEmpty();
            assertThat(observer.isCompleted()).isFalse();
            assertErrorCase(observer, INVALID_REQUEST);
        }

        @Test
        @MuteLogging
        @DisplayName("activation process")
        void activation() {
            // The type of a missing request cannot be read.
            subscriptionService.activate(null, activationObserver);
            assertThat(activationObserver.responses()).isEmpty();
            assertThat(activationObserver.isCompleted()).isFalse();
            assertErrorCase(activationObserver, INVALID_REQUEST);
        }

        @Test
        @MuteLogging
        @DisplayName("cancellation process")
        void cancellation() {
            var topic = newTopic();
            subscriptionService.subscribe(topic, observer);

            var rejectionMessage = "Execution breaking exception";
            var faultyObserver = new MemoizingObserver<Response>() {
                @Override
                public void onNext(Response value) {
                    super.onNext(value);
                    throw new RuntimeException(rejectionMessage);
                }
            };
            subscriptionService.cancel(observer.firstResponse(), faultyObserver);
            assertThat(faultyObserver.firstResponse()).isNotNull();
            assertThat(faultyObserver.isCompleted()).isFalse();
            assertErrorCase(faultyObserver, INTERNAL_ERROR);
        }
    }

    @Nested
    @DisplayName("reject calls for subscriptions on internal messages when")
    @MuteLogging
    class HandlingInternal {

        private Topic topicOnInternal() {
            return topic().forTarget(Targets.allOf(BankAccount.class));
        }

        @Test
        @DisplayName("subscribing")
        void subscribing() {
            var topic = topicOnInternal();

            subscriptionService.subscribe(topic, observer);

            assertThat(observer.responses()).isEmpty();
            assertThat(observer.isCompleted()).isFalse();
            assertErrorCase(observer, UNSUPPORTED_REQUEST);
        }

        @Test
        @DisplayName("activating")
        void activating() {
            var subscription = forgedSubscription();

            subscriptionService.activate(subscription, activationObserver);

            assertThat(activationObserver.responses()).isEmpty();
            assertThat(activationObserver.isCompleted()).isFalse();
            assertErrorCase(activationObserver, UNSUPPORTED_REQUEST);
        }

        @Test
        @DisplayName("cancelling")
        void cancelling() {
            var subscription = forgedSubscription();

            subscriptionService.cancel(subscription, cancellationObserver);

            assertThat(cancellationObserver.responses()).isEmpty();
            assertThat(cancellationObserver.isCompleted()).isFalse();
            assertErrorCase(cancellationObserver, UNSUPPORTED_REQUEST);
        }

        /**
         * Creates a subscription on a valid topic and then substitutes a topic
         * on an internal type.
         */
        private Subscription forgedSubscription() {
            var topic = newTopic();
            subscriptionService.subscribe(topic, observer);
            var subscription = observer.firstResponse();

            // Substitute another topic for existing subscription.
            var forgedSubscription = subscription.toBuilder()
                    .setTopic(topicOnInternal())
                    .build();
            return forgedSubscription;
        }
    }

    private static void assertErrorCase(MemoizingObserver<?> observer, ErrorCase expected) {
        var error = observer.getError();
        assertThat(error).isNotNull();
        assertThat(errorCaseOf(error)).isEqualTo(Optional.of(expected));
    }
}
