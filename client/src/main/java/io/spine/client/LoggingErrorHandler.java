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
import org.jspecify.annotations.Nullable;

import static java.lang.String.format;

final class LoggingErrorHandler extends LoggingHandler implements ErrorHandler {

    private final @Nullable Object param;

    LoggingErrorHandler(Logger logger, String messageFormat, @Nullable Object param) {
        super(logger, messageFormat);
        this.param = param;
    }

    @Override
    public void accept(Throwable throwable) {
        error(throwable).log(() -> format(messageFormat(), param));
    }
}
