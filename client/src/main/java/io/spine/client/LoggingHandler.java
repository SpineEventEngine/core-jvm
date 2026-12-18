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

import io.spine.logging.Logger;
import io.spine.logging.LoggingApi;

/**
 * Abstract base for error handlers that write a message to the associated logger.
 *
 * <p>The handler always uses {@linkplain Logger#atError() ERROR} level.
 */
abstract class LoggingHandler {

    private final Logger logger;
    private final String messageFormat;

    /**
     * Creates a new instance of the logging handler.
     *  @param logger
     *         the instance of the logger to use for reporting the error
     * @param messageFormat
     *         the formatting message for an error text
     */
    LoggingHandler(Logger logger, String messageFormat) {
        this.logger = logger;
        this.messageFormat = messageFormat;
    }

    final String messageFormat() {
        return messageFormat;
    }

    /** Obtains logging API at {@code ERROR} level. */
    protected final LoggingApi<?> error() {
        return logger.atError();
    }

    /** Obtains logging API at {@code ERROR} level and initializes it with the passed cause. */
    protected final LoggingApi<?> error(Throwable cause) {
        return error().withCause(cause);
    }
}
