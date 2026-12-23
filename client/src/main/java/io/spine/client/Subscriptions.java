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

package io.spine.client;

import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.grpc.ManagedChannel;
import io.grpc.stub.StreamObserver;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.Identifier;
import io.spine.client.grpc.SubscriptionServiceGrpc;
import io.spine.client.grpc.SubscriptionServiceGrpc.SubscriptionServiceBlockingStub;
import io.spine.client.grpc.SubscriptionServiceGrpc.SubscriptionServiceStub;
import io.spine.core.Response;
import io.spine.logging.Logger;
import io.spine.logging.WithLogging;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.grpc.StreamObservers.errorCaseOf;
import static io.spine.grpc.StreamObservers.noOpObserver;
import static io.spine.type.ProtoTexts.shortDebugString;
import static java.lang.String.format;

/**
 * Maintains the list of the <strong>active</strong> subscriptions created by the {@link Client}.
 *
 * <p>Subscriptions are created when a client application:
 * <ul>
 *     <li>{@linkplain ClientRequest#subscribeToEvent(Class) subscribes to events};
 *     <li>{@linkplain ClientRequest#subscribeTo(Class) subscribes to entity states};
 *     <li>{@linkplain ClientRequest#subscribe() subscribes to several targets at once},
 *         such as events and entity states;
 *     <li>{@linkplain CommandRequest#post() posts a command}, observing its outcome.
 * </ul>
 *
 * <p>Each of these requests makes one subscription, whatever the number of its targets.
 * One {@linkplain Subscriptions#cancel(Subscription) cancellation} ends the delivery of all
 * the targets of the subscription.
 *
 * <p>The subscriptions should be {@linkplain Subscriptions#cancel(Subscription) cancelled} after
 * an update is delivered to the client and no further updates are expected.
 *
 * <p>All remaining subscriptions are {@linkplain #cancelAll() cancelled} by the {@code Client}
 * when it {@linkplain Client#close() closes}.
 *
 * @see ClientRequest#subscribeTo(Class)
 * @see ClientRequest#subscribeToEvent(Class)
 * @see ClientRequest#subscribe()
 * @see CommandRequest#post()
 */
public final class Subscriptions implements WithLogging {

    private final SubscriptionServiceStub service;
    private final SubscriptionServiceBlockingStub blockingServiceStub;

    /**
     * The subscriptions of the client with their states.
     *
     * <p>Each change of a state is one atomic operation of the map, so only one of
     * the concurrent attempts to cancel a subscription sends the request.
     */
    private final ConcurrentMap<Subscription, State> items;

    /** How long to wait for the server to confirm that a subscription is active. */
    private final Timeout activationTimeout;
    private final @Nullable ErrorHandler streamingErrorHandler;
    private final @Nullable ServerErrorHandler serverErrorHandler;

    Subscriptions(ManagedChannel channel,
                  Timeout activationTimeout,
                  @Nullable ErrorHandler streamingErrorHandler,
                  @Nullable ServerErrorHandler serverErrorHandler) {
        this.service = SubscriptionServiceGrpc.newStub(channel);
        this.blockingServiceStub = SubscriptionServiceGrpc.newBlockingStub(channel);
        this.activationTimeout = activationTimeout;
        this.streamingErrorHandler = streamingErrorHandler;
        this.serverErrorHandler = serverErrorHandler;
        this.items = new ConcurrentHashMap<>();
    }

    /**
     * Generates a new subscription identifier.
     *
     * <p>The result is based upon UUID generation.
     *
     * @return new subscription identifier.
     */
    public static SubscriptionId generateId() {
        var formattedId = format("s-%s", Identifier.newUuid());
        return newId(formattedId);
    }

    /**
     * Wraps a given {@code String} as a subscription identifier.
     *
     * <p>Should not be used in production. Use {@linkplain #generateId() automatic generation}
     * instead.
     *
     * @return new subscription identifier.
     */
    public static SubscriptionId newId(String value) {
        return SubscriptionId.newBuilder()
                             .setValue(value)
                             .build();
    }

    /**
     * Creates a new subscription with the given {@link Topic} and a random ID.
     *
     * @param topic
     *         subscription topic
     * @return new subscription
     */
    public static Subscription from(Topic topic) {
        checkNotNull(topic);

        var id = generateId();
        var subscription = Subscription.newBuilder()
                .setId(id)
                .setTopic(topic)
                .build();
        return subscription;
    }

    /**
     * Subscribes to a topic of the given targets, and waits until the subscription is active.
     *
     * <p>The updates of the subscription go to the consumers of the targets that they match.
     *
     * <p>If the activation fails, or the server does not confirm it in time, the error goes to
     * the handler of streaming errors. The returned subscription then brings no updates, and
     * there is no need to cancel it.
     *
     * @param topics
     *         the factory of the topic
     * @param targets
     *         the targets of the topic with their consumers, in the order of the targets
     * @param streamingErrorHandler
     *         the handler of an error of the stream of updates, or {@code null} to log
     *         such an error
     * @return the subscription
     * @throws io.grpc.StatusRuntimeException
     *         if the server refuses the subscription, or the current thread is interrupted
     * @see #cancel(Subscription)
     */
    Subscription subscribeTo(TopicFactory topics,
                             List<ObservedTarget> targets,
                             @Nullable ErrorHandler streamingErrorHandler) {
        var subscription = create(topics, targets);
        activate(subscription, targets, streamingErrorHandler);
        return subscription;
    }

    /**
     * Subscribes to a topic of the given targets as
     * {@link #subscribeTo(TopicFactory, List, ErrorHandler) subscribeTo()} does, but keeps
     * the subscription only if it is active.
     *
     * @return the active subscription, or {@code null} if the activation failed
     * @throws io.grpc.StatusRuntimeException
     *         if the server refuses the subscription, or the current thread is interrupted
     */
    @Nullable Subscription subscribeOrDiscard(TopicFactory topics,
                                              List<ObservedTarget> targets,
                                              @Nullable ErrorHandler streamingErrorHandler) {
        var subscription = create(topics, targets);
        var active = activate(subscription, targets, streamingErrorHandler);
        return active ? subscription : null;
    }

    /**
     * Creates a subscription to a topic of the given targets, without activating it.
     */
    private Subscription create(TopicFactory topics, List<ObservedTarget> targets) {
        var topic = topics.forTargets(
                targets.stream()
                       .map(ObservedTarget::getTarget)
                       .collect(toImmutableList())
        );
        return blockingServiceStub.subscribe(topic);
    }

    /**
     * Activates the subscription, and waits until the server confirms that.
     *
     * <p>Remembers the subscription first, because its updates may come before this
     * method returns. If the activation fails, discards the subscription.
     *
     * @return {@code true} if the subscription is active
     * @throws io.grpc.StatusRuntimeException
     *         if the current thread is interrupted
     */
    private boolean activate(Subscription subscription,
                             List<ObservedTarget> targets,
                             @Nullable ErrorHandler streamingErrorHandler) {
        add(subscription);
        var observers = targets.stream()
                .map(target -> target.observerFor(subscription))
                .collect(toImmutableList());
        var observer = new RoutingObserver(observers, streamingErrorHandler);
        var waiter = new ActivationWaiter(observer, activationTimeout);
        service.activate(subscription, waiter);
        var active = false;
        try {
            active = waiter.await();
        } finally {
            if (!active) {
                discard(subscription);
            }
        }
        return active;
    }

    /**
     * Forgets the subscription that was not activated, and asks the server to cancel it,
     * unless that is already requested.
     *
     * <p>The server may have cancelled the subscription already, so its answer is ignored.
     */
    private void discard(Subscription subscription) {
        var previous = items.remove(subscription);
        if (previous == State.KNOWN) {
            service.cancel(subscription, noOpObserver());
        }
    }

    /** Remembers the passed subscription for future use. */
    private void add(Subscription s) {
        items.put(checkNotNull(s), State.KNOWN);
    }

    /**
     * Requests cancellation of the passed subscription.
     *
     * <p>The cancellation of the subscription is done asynchronously.
     *
     * <p>If the server cannot cancel the subscription, the {@link ServerErrorHandler} of
     * the client receives the subscription and the error case.
     *
     * <p>It is safe to cancel a subscription several times, for example, both in its consumer
     * and in the code that made the subscription. While the server handles a request, the method
     * does not send another one.
     *
     * @return {@code true} if the cancellation was requested, {@code false} if the subscription
     *         is unknown, already cancelled, or being cancelled
     */
    @CanIgnoreReturnValue
    public boolean cancel(Subscription s) {
        checkNotNull(s);
        var requested = items.replace(s, State.KNOWN, State.CANCELLING);
        if (requested) {
            service.cancel(s, new CancellationObserver(s));
        }
        return requested;
    }

    /**
     * Requests cancellation of all subscriptions.
     */
    public void cancelAll() {
        // Create the copy for iterating to avoid `ConcurrentModificationException` on removal.
        ImmutableSet.copyOf(items.keySet())
                    .forEach(this::cancel);
    }

    @VisibleForTesting
    boolean contains(Subscription s) {
        return items.containsKey(s);
    }

    /**
     * Verifies if there are any active subscriptions.
     */
    public boolean isEmpty() {
        return items.isEmpty();
    }

    /**
     * The state of a subscription that the client remembers.
     */
    private enum State {

        /** The subscription is made, and its cancellation is not requested. */
        KNOWN,

        /** The cancellation is requested, but the server has not answered yet. */
        CANCELLING
    }

    /**
     * Handles responses of cancellation requests.
     *
     * <p>An error case returned by the server goes to the {@link ServerErrorHandler}. Any other
     * failure of the call, and a response with an unexpected status, go to the streaming
     * {@link ErrorHandler}.
     */
    private final class CancellationObserver implements StreamObserver<Response> {

        private static final String UNABLE_TO_CANCEL = "Unable to cancel the subscription `%s`.";
        private final Subscription subscription;

        private CancellationObserver(Subscription subscription) {
            this.subscription = checkNotNull(subscription);
        }

        @Override
        public void onNext(Response response) {
            if (response.isOk()) {
                return;
            }
            if (response.isError()) {
                serverErrorHandler().accept(subscription, response.errorCase());
                return;
            }
            var statusCase = response.getStatus().getStatusCase();
            streamingErrorHandler().accept(new IllegalStateException(
                    format("Cannot handle the response status `%s`.", statusCase)));
        }

        @Override
        public void onError(Throwable t) {
            // Allow another attempt.
            items.replace(subscription, State.CANCELLING, State.KNOWN);
            errorCaseOf(t).ifPresentOrElse(
                    errorCase -> serverErrorHandler().accept(subscription, errorCase),
                    () -> streamingErrorHandler().accept(t)
            );
        }

        @Override
        public void onCompleted() {
            items.remove(subscription);
        }

        private ErrorHandler streamingErrorHandler() {
            return Optional.ofNullable(Subscriptions.this.streamingErrorHandler)
                           .orElse(new LoggingErrorHandler(
                                   logger(), UNABLE_TO_CANCEL, shortDebugString(subscription)
                           ));
        }

        private ServerErrorHandler serverErrorHandler() {
            return Optional.ofNullable(Subscriptions.this.serverErrorHandler)
                           .orElse(new LoggingServerErrorHandler(
                                   logger(), UNABLE_TO_CANCEL + " Returned error case: `%s`."
                           ));
        }

        private Logger logger() {
            return Subscriptions.this.logger();
        }
    }
}
