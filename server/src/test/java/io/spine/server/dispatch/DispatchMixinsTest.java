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

package io.spine.server.dispatch;

import io.spine.server.dispatch.given.Given;
import io.spine.validation.FieldAwareMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

/**
 * Tests of mixins related to the framework message dispatching.
 */
class DispatchMixinsTest {

    private static final String SHOULD_MAKE_FIELDS_REACHABLE =
            "should override `readValue` so that the fields are reachable";

    @Test
    @DisplayName("`BatchDispatchOutcomeMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void batchDispatchOutcomeMixin() {
        checkReachable(BatchDispatchOutcome.getDefaultInstance());
    }

    @Test
    @DisplayName("`DispatchOutcomeMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void dispatchOutcomeMixin() {
        checkReachable(DispatchOutcome.getDefaultInstance());
    }

    @Test
    @DisplayName("`DispatchOutcomeMixin` should provide a `hasRejection` shortcut")
    void dispatchOutcomeMixinHasRejectionShortcut() {
        var noRejectionOutcome = DispatchOutcome.getDefaultInstance();
        assertThat(noRejectionOutcome.hasRejection()).isFalse();
        var event = Given.rejectionEvent();
        var rejectionSuccessOutcome = Success.newBuilder()
                .setRejection(event)
                .build();
        var rejectionOutcome = DispatchOutcome.newBuilder()
                .setSuccess(rejectionSuccessOutcome)
                .setPropagatedSignal(event.messageId())
                .build();
        assertThat(rejectionOutcome.hasRejection()).isTrue();
    }

    @Test
    @DisplayName("`IgnoreMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void ignoreMixin() {
        checkReachable(Ignore.getDefaultInstance());
    }

    @Test
    @DisplayName("`InterruptionMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void interruptionMixin() {
        checkReachable(Interruption.getDefaultInstance());
    }

    @Test
    @DisplayName("`ProducedCommandsMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void producedCommandsMixin() {
        checkReachable(ProducedCommands.getDefaultInstance());
    }

    @Test
    @DisplayName("`ProducedEventsMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void producedEventsMixin() {
        checkReachable(ProducedEvents.getDefaultInstance());
    }

    @Test
    @DisplayName("`SuccessMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void successMixin() {
        checkReachable(Success.getDefaultInstance());
    }

    private static void checkReachable(FieldAwareMessage msg) {
        assertThat(msg.checkFieldsReachable()).isTrue();
    }
}
