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

package io.spine.server.commandbus;

import com.google.common.truth.Correspondence;
import io.spine.base.Time;
import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.core.CommandId;
import io.spine.protobuf.AnyPacker;
import io.spine.server.type.CommandEnvelope;
import io.spine.test.command.CmdEmpty;
import io.spine.test.commandbus.command.CmdBusCreateLabels;
import io.spine.test.commandbus.command.CmdBusCreateProject;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.validation.ConstraintViolation;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.commandbus.CommandValidator.inspect;
import static io.spine.server.commandbus.Given.CommandMessage.createProjectMessage;
import static io.spine.testing.core.given.GivenCommandContext.withRandomActor;
import static io.spine.string.TemplateStrings.format;

@DisplayName("`CommandValidator` violation check should")
class CommandValidatorViolationCheckTest {

    private static final Correspondence<@NonNull ConstraintViolation, @NonNull String>
            messageFormatContains = Correspondence.from(
                    (actual, expected) -> format(actual.getMessage()).contains(expected),
                    "has message format"
            );

    @Test
    @DisplayName("validate command and return empty violations list if command is valid")
    void returnNothingForValidCmd() {
        var cmd = Given.ACommand.createProject();

        var violations = inspectCommand(cmd);

        assertThat(violations)
                .isEmpty();
    }

    @Test
    @DisplayName("not allow commands without IDs")
    void notAllowDefaultId() {
        var cmd = Given.ACommand.createProject();
        var unidentifiableCommand = cmd.toBuilder()
                .setId(CommandId.getDefaultInstance())
                .buildPartial();
        var violations = inspectCommand(unidentifiableCommand);

        assertThat(violations)
                .hasSize(1);
    }

    @Test
    @DisplayName("return violations if command has invalid `Message`")
    void notAllowInvalidMessage() {
        var invalidMessagePacked = AnyPacker.pack(CmdBusCreateProject.getDefaultInstance());
        var commandWithEmptyMessage = Command.newBuilder()
                .setId(CommandId.generate())
                .setMessage(invalidMessagePacked)
                .setContext(withRandomActor())
                .build();

        var violations = inspectCommand(commandWithEmptyMessage);

        var assertViolations = assertThat(violations);
        assertViolations
                .hasSize(2);
    }

    @Test
    @DisplayName("return violations if command has invalid context")
    void notAllowInvalidContext() {
        var factory = new TestActorRequestFactory(getClass());
        var command = factory.createCommand(createProjectMessage(), Time.currentTime());
        var commandWithoutContext = command.toBuilder()
                .setContext(CommandContext.getDefaultInstance())
                .buildPartial();

        var violations = inspectCommand(commandWithoutContext);
        assertThat(violations)
                .hasSize(1);
    }

    @Test
    @DisplayName("allow empty command messages")
    void emptyMessage() {
        var factory = new TestActorRequestFactory(getClass());
        var emptyCommand = factory.createCommand(CmdEmpty.getDefaultInstance());
        var violations = inspectCommand(emptyCommand);
        assertThat(violations)
                .comparingElementsUsing(messageFormatContains)
                .doesNotContain("command target ID");
    }

    @Test
    @DisplayName("allow messages without an ID as a first field")
    void noId() {
        var factory = new TestActorRequestFactory(getClass());
        var msg = CmdBusCreateLabels.newBuilder()
                .addLabel("red")
                .addLabel("green")
                .addLabel("blue")
                .build();
        var command = factory.createCommand(msg);
        var violations = inspectCommand(command);
        assertThat(violations)
                .isEmpty();
    }

    private static List<ConstraintViolation> inspectCommand(Command command) {
        return inspect(CommandEnvelope.of(command));
    }
}
