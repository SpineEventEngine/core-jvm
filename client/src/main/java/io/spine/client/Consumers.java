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
import com.google.protobuf.Message;
import io.grpc.stub.StreamObserver;
import io.spine.logging.WithLogging;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A collection of message consumers that delivers messages to them.
 *
 * <p>This class is a bridge between gRPC to which it connects via exposed
 * {@link #toObserver() StreamObserver} and functional API of {@link Consumer}s
 * collected via {@link Builder}.
 *
 * <p>There are two types of errors that may occur when delivering messages to the consumers:
 * <ol>
 *     <li><strong>Streaming errors</strong> occur on the
 *      {@linkplain StreamObserver#onError(Throwable) level of gRPC}. When such an error occurs,
 *      no further messages will be delivered. To handle such an error, please
 *      supply a streaming {@link Builder#onStreamingError(ErrorHandler) ErrorHandler}.
 *      If no handler is configured, the default implementation will log the error.
 *
 *     <li><strong>Consuming errors</strong> occur when one of the consumers throws. Such an error
 *     does not prevent delivery of a message to other consumers. To handle such an error, please
 *     supply a {@link Builder#onConsumingError(ConsumerErrorHandler) ConsumingErrorHandler}.
 *     If no handler is configured, the default implementation will log the error.
 * </ol>
 *
 * @param <M>
 *         the type of consumed messages
 */
final class Consumers<M extends Message> implements WithLogging {

    private final ImmutableSet<Consumer<M>> consumers;
    private final ErrorHandler streamingErrorHandler;
    private final ConsumerErrorHandler<M> consumingErrorHandler;

    private Consumers(Builder<M> builder) {
        this.consumers = builder.consumers.build();
        checkState(!consumers.isEmpty(), "At least one message consumer must be supplied.");
        this.streamingErrorHandler = ifNullUse(
                builder.streamingErrorHandler,
                () -> ErrorHandler.logError(
                        this.logger(), "Error receiving a message of the type `%s`.",
                        builder.type)
        );
        this.consumingErrorHandler = ifNullUse(
                builder.consumingErrorHandler,
                () -> ConsumerErrorHandler.logError(
                        this.logger(),
                        "The consumer `%s` could not handle the message of the type `%s`.",
                        builder.type)
        );
    }

    private static <H>
    H ifNullUse(@Nullable H errorHandler, Supplier<? extends H> defaultHandler) {
        return errorHandler == null
               ? defaultHandler.get()
               : errorHandler;
    }

    /**
     * Creates a builder of the consumers of messages of the given type.
     */
    static <M extends Message> Builder<M> newBuilder(Class<M> type) {
        return new Builder<>(type);
    }

    /**
     * Creates the observer for obtaining messages via gRPC.
     */
    StreamObserver<M> toObserver() {
        return new DeliveringObserver();
    }

    /**
     * Delivers messages to all the consumers.
     *
     * <p>If a streaming error occurs, passes it to {@link Consumers#streamingErrorHandler}.
     */
    private final class DeliveringObserver implements StreamObserver<M> {

        /**
         * Delivers the message to consumers.
         *
         * <p>If a consumer method throws, the {@code Throwable} is passed
         * to {@link #consumingErrorHandler}, and the message is passed to remaining consumers.
         */
        @Override
        public void onNext(M message) {
            consumers.forEach(consumer -> {
                try {
                    consumer.accept(message);
                } catch (Throwable t) {
                    consumingErrorHandler.accept(consumer, t);
                }
            });
        }

        @Override
        public void onError(Throwable t) {
            streamingErrorHandler.accept(t);
        }

        @Override
        public void onCompleted() {
            // Do nothing.
        }
    }

    /**
     * The builder for the collection of consumers of messages of the specified type.
     *
     * @param <M>
     *         the type of the messages delivered to consumers
     */
    static final class Builder<M extends Message> {

        private final Class<M> type;
        private final ImmutableSet.Builder<Consumer<M>> consumers = ImmutableSet.builder();
        private @Nullable ErrorHandler streamingErrorHandler;
        private @Nullable ConsumerErrorHandler<M> consumingErrorHandler;

        private Builder(Class<M> type) {
            this.type = checkNotNull(type);
        }

        /**
         * Adds a consumer, unless an equal one is already added.
         */
        @CanIgnoreReturnValue
        Builder<M> add(Consumer<M> consumer) {
            consumers.add(checkNotNull(consumer));
            return this;
        }

        /**
         * Assigns a handler for the error reported to
         * {@link StreamObserver#onError(Throwable)} of
         * the {@link StreamObserver} responsible for delivering messages
         * to the consumers.
         *
         * <p>Once this handler is called, no more messages will be delivered to consumers.
         *
         * @see #onConsumingError(ConsumerErrorHandler)
         */
        @CanIgnoreReturnValue
        Builder<M> onStreamingError(ErrorHandler handler) {
            streamingErrorHandler = checkNotNull(handler);
            return this;
        }

        /**
         * Assigns a handler for an error that may occur in the code of one of the consumers.
         *
         * <p>After this handler is called, remaining consumers will get the message as usual.
         *
         * @see #onStreamingError(ErrorHandler)
         */
        @CanIgnoreReturnValue
        Builder<M> onConsumingError(ConsumerErrorHandler<M> handler) {
            consumingErrorHandler = checkNotNull(handler);
            return this;
        }

        /**
         * Creates the collection of the added consumers.
         *
         * @throws IllegalStateException
         *         if no consumer was added
         */
        Consumers<M> build() {
            return new Consumers<>(this);
        }
    }
}
