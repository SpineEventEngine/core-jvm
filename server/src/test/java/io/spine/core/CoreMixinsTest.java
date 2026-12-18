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

package io.spine.core;

import io.spine.core.given.CoreMixinsTestEnv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

/**
 * Tests of mixins for {@code core} {@code Message}s.
 */
class CoreMixinsTest {

    private static final String SHOULD_MAKE_FIELDS_REACHABLE =
            "should define `readValue` so that the fields are reachable";

    @Test
    @DisplayName("`CommandIdMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void commandIdMixin() {
        var msg = CommandId.generate();
        assertThat(msg.checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`CommandMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void commandMixin() {
        var command = CoreMixinsTestEnv.command();
        assertThat(command.checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`EventContextMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void eventContextMixin() {
        var event = CoreMixinsTestEnv.event();
        assertThat(event.getContext()
                        .checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`EventIdMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void eventIdMixin() {
        var event = CoreMixinsTestEnv.event();
        assertThat(event.getId()
                        .checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`EventMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void eventMixin() {
        var event = CoreMixinsTestEnv.event();
        assertThat(event.checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`MessageIdMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    void messageIdMixin() {
        var messageId = CoreMixinsTestEnv.messageId();
        assertThat(messageId.checkFieldsReachable()).isTrue();
    }

    @Test
    @DisplayName("`OriginMixin` " + SHOULD_MAKE_FIELDS_REACHABLE)
    @SuppressWarnings("OptionalGetWithoutIsPresent")    // Checked by `Truth8.assertThat()`.
    void originIdMixin() {
        var origin = CoreMixinsTestEnv.event().origin();
        assertThat(origin).isPresent();
        assertThat(origin.get()
                         .checkFieldsReachable()).isTrue();
    }
}
