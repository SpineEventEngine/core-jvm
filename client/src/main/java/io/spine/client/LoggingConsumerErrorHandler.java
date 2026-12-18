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

import static io.spine.client.DelegatingConsumer.toRealConsumer;
import static java.lang.String.format;

/**
 * Logs the fact of the error using the {@code ERROR} level of the passed logger.
 *
 * @param <M>
 *         the type of the messages delivered to the consumer
 */
final class LoggingConsumerErrorHandler<M extends Message>
        extends LoggingHandlerWithType
        implements ConsumerErrorHandler<M> {

    /**
     * Creates a new instance of the logging handler.
     *
     * @param logger
     *         the instance of the logger to use for reporting the error
     * @param messageFormat
     *         the formatting message where the first parameter is the consumer that caused
     *         the error, and the second parameter is the type of the message that caused the error
     * @param type
     *         the type of the message that caused the error
     */
    LoggingConsumerErrorHandler(Logger logger,
                                String messageFormat,
                                Class<? extends Message> type) {
        super(logger, messageFormat, type);
    }

    @Override
    public void accept(MessageConsumer<M, ?> consumer, Throwable throwable) {
        var consumerToReport = toRealConsumer(consumer);
        error(throwable).log(() -> format(messageFormat(), consumerToReport, typeName()));
    }
}
