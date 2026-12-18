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

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.type.Classes.sourceName;

/**
 * Abstract base for logging handlers that contain information about a type.
 */
@SuppressWarnings("NonApiType") // https://github.com/SpineEventEngine/core-java/issues/1526
abstract class LoggingHandlerWithType extends LoggingHandler {

    private final Class<? extends Message> type;

    LoggingHandlerWithType(Logger logger,
                           String messageFormat,
                           Class<? extends Message> type) {
        super(logger, messageFormat);
        this.type = checkNotNull(type);
    }

    final String typeName() {
        return sourceName(type);
    }
}
