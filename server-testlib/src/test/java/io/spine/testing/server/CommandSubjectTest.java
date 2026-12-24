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

package io.spine.testing.server;

import com.google.common.truth.Subject;
import io.spine.base.CommandMessage;
import io.spine.client.CommandFactory;
import io.spine.core.Command;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.server.given.entity.TuTaskId;
import io.spine.testing.server.given.entity.command.TuAddComment;
import io.spine.testing.server.given.entity.command.TuCreateTask;
import org.junit.jupiter.api.DisplayName;

import static io.spine.base.Identifier.newUuid;
import static io.spine.testing.server.CommandSubject.commands;

@DisplayName("`CommandSubject` should")
class CommandSubjectTest
        extends EmittedMessageSubjectTest<CommandSubject, Command, CommandMessage> {

    private static final CommandFactory commands =
            new TestActorRequestFactory(CommandSubjectTest.class).command();

    @Override
    protected Subject.Factory<CommandSubject, Iterable<Command>> subjectFactory() {
        return commands();
    }

    @Override
    Command createMessage() {
        return newCommand(
                TuAddComment
                        .newBuilder()
                        .setId(generateTaskId())
                        .build()
        );
    }

    @Override
    Command createAnotherMessage() {
        return newCommand(
                TuCreateTask
                        .newBuilder()
                        .setId(generateTaskId())
                        .build()
        );
    }

    private static Command newCommand(CommandMessage msg) {
        return commands.create(msg);
    }

    private static TuTaskId generateTaskId() {
        return TuTaskId
                .newBuilder()
                .setValue(newUuid())
                .build();
    }
}
