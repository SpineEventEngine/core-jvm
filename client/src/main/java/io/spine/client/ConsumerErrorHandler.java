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

import com.google.protobuf.Message;
import io.spine.logging.Logger;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Functional interface for handlers of errors caused by consumers of messages.
 *
 * @param <M>
 *         the type of messages delivered to consumers
 * @see SubscribingRequest#onConsumingError(ConsumerErrorHandler)
 */
@FunctionalInterface
public interface ConsumerErrorHandler<M extends Message>
        extends BiConsumer<Consumer<M>, Throwable> {

    /**
     * Obtains the handler that logs the fact of the error using
     * the {@code ERROR} level of the passed logger.
     *
     * @param logger
     *         the instance of the logger to use for reporting the error
     * @param messageFormat
     *         the formatting message where the first parameter is the consumer which caused
     *         the error, and the second parameter is the type of the message which caused the error
     * @param <M>
     *         the type of the messages delivered to the consumer
     * @return the logging error handler
     */
    @SuppressWarnings("NonApiType") // https://github.com/SpineEventEngine/core-java/issues/1526
    static <M extends Message>
    ConsumerErrorHandler<M> logError(Logger logger,
                                     String messageFormat,
                                     Class<? extends Message> type) {
        return new LoggingConsumerErrorHandler<>(logger, messageFormat, type);
    }
}
