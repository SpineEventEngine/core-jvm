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

import com.google.protobuf.Empty;
import io.spine.system.server.HandlerFailedUnexpectedly;
import io.spine.testing.server.blackbox.event.BbProjectDone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import java.util.logging.Logger;

import static io.spine.base.Errors.causeOf;
import static io.spine.testing.server.blackbox.given.Given.someMessageId;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`FailedHandlerGuard` should")
final class FailedHandlerGuardTest extends DiagnosticLoggingTest {

    private FailedHandlerGuard guard;

    @BeforeEach
    void initGuard() {
        guard = new FailedHandlerGuard();
    }

    @Test
    @DisplayName("log `HandlerFailedUnexpectedly` event")
    void tolerateException() {
        guard.tolerateFailures();
        var error = causeOf(new IllegalStateException("Test exception. The handler is OK."));
        guard.on(
                HandlerFailedUnexpectedly.newBuilder()
                        .setEntity(entity())
                        .setHandledSignal(someMessageId())
                        .setError(error)
                        .build()
        );
        assertLogged(error.getMessage());
    }

    @Test
    @DisplayName("fail test on `HandlerFailedUnexpectedly` event")
    void failTest() {
        var error = causeOf(new IllegalStateException("Test exception. Handler is fine."));
        assertThrows(AssertionFailedError.class, () -> guard.on(
                HandlerFailedUnexpectedly.newBuilder()
                        .setEntity(entity())
                        .setHandledSignal(someMessageId())
                        .setError(error)
                        .build()
        ));
    }

    @Test
    @DisplayName("log the type names if an earlier version wrote type URLs")
    void logTypeNames() {
        guard.tolerateFailures();
        var entity = inEarlierForm(entity());
        var signal = inEarlierForm(someMessageId());
        var error = causeOf(new IllegalStateException("Test exception. The handler is OK."));
        guard.on(
                HandlerFailedUnexpectedly.newBuilder()
                        .setEntity(entity)
                        .setHandledSignal(signal)
                        .setError(error)
                        .build()
        );
        assertTypeNameLogged(Empty.class);
        assertTypeNameLogged(BbProjectDone.class);
    }

    @Override
    protected Logger logger() {
        return Logger.getLogger(FailedHandlerGuard.class.getName());
    }
}
