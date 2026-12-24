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

package io.spine.server.type;

import io.spine.client.ActorRequestFactory;
import io.spine.core.Command;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.client.command.TestCommandMessage;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

@DisplayName("`CommandEnvelope` should")
class CommandEnvelopeTest extends MessageEnvelopeTest<Command, CommandEnvelope, CommandClass> {

    private final TestActorRequestFactory requestFactory =
            new TestActorRequestFactory(CommandEnvelopeTest.class);

    @Override
    protected Command outerObject() {
        return requestFactory.generateCommand();
    }

    @Override
    protected CommandEnvelope toEnvelope(Command obj) {
        return CommandEnvelope.of(obj);
    }

    @Override
    protected CommandClass getMessageClass(Command obj) {
        return CommandClass.of(obj);
    }

    @Test
    @DisplayName("obtain command context")
    void getCommandContext() {
        var command = outerObject();
        var envelope = toEnvelope(command);
        assertThat(envelope.context())
                .isEqualTo(command.context());
        assertThat(envelope.context())
                .isSameInstanceAs(envelope.context());
    }

    @Test
    @DisplayName("obtain actor context")
    void getActorContext() {
        var command = outerObject();
        var envelope = toEnvelope(command);

        assertThat(envelope.actorContext())
                .isEqualTo(command.actorContext());
    }

    @Test
    @DisplayName("obtain type of given command")
    void getCommandType() {
        var command = requestFactory.generateCommand();

        var typeName = CommandEnvelope.of(command)
                                      .messageTypeName();
        assertThat(typeName)
                .isEqualTo(TypeName.of(TestCommandMessage.class));
    }
}
