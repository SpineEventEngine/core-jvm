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

import com.google.common.testing.NullPointerTester;
import com.google.common.truth.Truth;
import io.spine.base.Error;
import io.spine.base.Identifier;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.core.MessageId;
import io.spine.server.dispatch.given.Given;
import io.spine.server.dispatch.given.event.DispatchCreated;
import io.spine.server.type.given.GivenEvent;
import io.spine.testing.TestValues;
import io.spine.testing.core.given.GivenVersion;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.extensions.proto.ProtoTruth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;

@DisplayName("`DispatchOutcomeHandler` should")
public final class DispatchOutcomeHandlerTest {

    @Test
    @DisplayName("allow default doNothing handlers")
    void allowDefaultHandlers() {
        var outcome = DispatchOutcome.getDefaultInstance();
        var handler = DispatchOutcomeHandler.from(outcome);
        assertThat(handler.handle()).isEqualTo(outcome);
    }

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        var outcome = DispatchOutcome.getDefaultInstance();
        var handler = DispatchOutcomeHandler.from(outcome);
        new NullPointerTester().testAllPublicInstanceMethods(handler);
    }

    @Nested
    @DisplayName("handle")
    final class Handle {

        @Test
        @DisplayName("error outcome")
        void error() {
            var error = Error.newBuilder()
                    .setCode(1)
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setError(error)
                    .setPropagatedSignal(GivenEvent.arbitrary().messageId())
                    .build();
            List<Error> errors = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onError(errors::add)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(errors).containsExactly(error);
        }

        @Test
        @DisplayName("success outcome")
        void success() {
            var success = Success.getDefaultInstance();
            var outcome = DispatchOutcome.newBuilder()
                    .setSuccess(success)
                    .setPropagatedSignal(GivenEvent.arbitrary().messageId())
                    .build();
            List<Success> successes = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onSuccess(successes::add)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(successes).containsExactly(success);
        }

        @Test
        @DisplayName("produced events outcome")
        void events() {
            var event = Given.event();
            var success = Success.newBuilder()
                    .setProducedEvents(ProducedEvents.newBuilder()
                                               .addEvent(event)
                                               .build())
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setSuccess(success)
                    .setPropagatedSignal(event.messageId())
                    .build();
            List<Event> events = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onEvents(events::addAll)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(events).containsExactly(event);
        }

        @Test
        @DisplayName("produced commands outcome")
        void commands() {
            var command = Given.command();
            var success = Success.newBuilder()
                    .setProducedCommands(ProducedCommands.newBuilder()
                                                 .addCommand(command)
                                                 .build())
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setSuccess(success)
                    .setPropagatedSignal(command.messageId())
                    .build();
            List<Command> commands = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onCommands(commands::addAll)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(commands).containsExactly(command);
        }

        @Test
        @DisplayName("rejection outcome")
        void rejection() {
            var rejection = Given.rejectionEvent();
            var error = Success.newBuilder()
                    .setRejection(rejection)
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setSuccess(error)
                    .setPropagatedSignal(rejection.messageId())
                    .build();
            List<Event> rejections = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onRejection(rejections::add)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            Truth.assertThat(rejections)
                 .containsExactly(rejection);
        }

        @Test
        @DisplayName("interruption outcome")
        void interruption() {
            var messageId = MessageId.newBuilder()
                    .setId(Identifier.pack(TestValues.randomString()))
                    .setTypeName(TypeName.of(DispatchCreated.class).value())
                    .setVersion(GivenVersion.withNumber(21))
                    .build();
            var interruption = Interruption.newBuilder()
                    .setStoppedAt(messageId)
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setInterrupted(interruption)
                    .setPropagatedSignal(messageId)
                    .build();
            List<Interruption> interruptions = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onInterruption(interruptions::add)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(interruptions).containsExactly(interruption);
        }

        @Test
        @DisplayName("ignore outcome")
        void ignore() {
            var ignore = Ignore.newBuilder()
                    .setReason(TestValues.randomString())
                    .build();
            var outcome = DispatchOutcome.newBuilder()
                    .setIgnored(ignore)
                    .setPropagatedSignal(GivenEvent.arbitrary().messageId())
                    .build();
            List<Ignore> ignored = new ArrayList<>();
            var result = DispatchOutcomeHandler
                    .from(outcome)
                    .onIgnored(ignored::add)
                    .handle();
            assertThat(result).isEqualTo(outcome);
            assertThat(ignored).containsExactly(ignore);
        }
    }
}
