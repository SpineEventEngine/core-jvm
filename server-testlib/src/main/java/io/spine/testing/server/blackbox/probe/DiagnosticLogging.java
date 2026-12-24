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

package io.spine.testing.server.blackbox.probe;

import com.google.errorprone.annotations.FormatMethod;
import com.google.errorprone.annotations.FormatString;
import io.spine.logging.WithLogging;
import io.spine.system.server.DiagnosticEvent;

import static io.spine.type.Json.toJson;
import static java.lang.String.format;

/**
 * Provides a handy shortcut for logging exceptions that happened during
 * {@linkplain DiagnosticEvent events} handling.
 */
interface DiagnosticLogging extends WithLogging {

    /**
     * Performs exception logging of the supplied {@code event}.
     *
     * @param errorMessage
     *         the error message to log
     * @param formatArgs
     *         the arguments, if any, for the error message
     */
    @FormatMethod
    default void log(DiagnosticEvent event,
                     @FormatString String errorMessage,
                     Object... formatArgs) {
        var msg = format(errorMessage, formatArgs);
        log(msg, event);
    }

    /**
     * Performs exception logging of the supplied {@code event}.
     *
     * @param msg
     *         the formatted error message to log
     */
    @SuppressWarnings("FloggerLogString")
    default void log(String msg, DiagnosticEvent event) {
        var errorLogger = logger().atError();
        var loggingEnabled = errorLogger.isEnabled();
        var eventJson = toJson(event);
        if (loggingEnabled) {
            errorLogger.log(() -> msg);
            errorLogger.log(() -> eventJson);
        } else {
            @SuppressWarnings("UseOfSystemOutOrSystemErr")
            // Edge case for disabled/misconfigured logging.
            var stderr = System.err;
            stderr.println(msg);
            stderr.println(eventJson);
        }
    }
}
