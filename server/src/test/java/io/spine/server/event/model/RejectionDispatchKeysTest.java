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

package io.spine.server.event.model;

import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject;
import io.spine.server.event.model.given.subscriber.RejectionSubscriber;
import io.spine.server.type.EventClass;
import io.spine.testing.UtilityClassTest;
import io.spine.testing.server.model.ModelTests;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`RejectionDispatchKeys` should")
final class RejectionDispatchKeysTest extends UtilityClassTest<RejectionDispatchKeys> {

    RejectionDispatchKeysTest() {
        super(RejectionDispatchKeys.class);
    }

    @Test
    @DisplayName("create a valid key")
    @SuppressWarnings("ResultOfMethodCallIgnored")
    void createValidKey() {
        assertDoesNotThrow(() -> {
            var method = ModelTests.getMethod(RejectionSubscriber.class, "rejectionWithCommand");
            RejectionDispatchKeys.of(EventClass.from(SigCannotCreateProject.class), method);
        });
        assertDoesNotThrow(() -> {
            var method = ModelTests.getMethod(RejectionSubscriber.class,
                                              "rejectionWithCommandAndCtx");
            RejectionDispatchKeys.of(EventClass.from(SigCannotCreateProject.class), method);
        });
    }

    @Test
    @DisplayName("not create keys for rejections without a cause")
    @SuppressWarnings("ResultOfMethodCallIgnored")
    void notCreateKeyForRejectionsWithoutCause() {
        assertThrows(IllegalArgumentException.class, () -> {
            var method = ModelTests.getMethod(RejectionSubscriber.class,
                                              "rejectionWithoutCommand");
            RejectionDispatchKeys.of(EventClass.from(SigCannotCreateProject.class), method);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            var method = ModelTests.getMethod(RejectionSubscriber.class, "rejectionWithCtx");
            RejectionDispatchKeys.of(EventClass.from(SigCannotCreateProject.class), method);
        });
    }
}
