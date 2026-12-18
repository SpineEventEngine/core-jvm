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
import io.spine.base.Identifier;
import io.spine.core.CommandId;
import io.spine.core.EventId;
import io.spine.core.MessageId;
import io.spine.system.server.CannotDispatchDuplicateCommand;
import io.spine.system.server.CannotDispatchDuplicateEvent;
import io.spine.system.server.ConstraintViolated;
import io.spine.system.server.EntityTypeName;
import io.spine.system.server.RoutingFailed;
import io.spine.testing.server.blackbox.command.BbCreateProject;
import io.spine.testing.server.blackbox.event.BbProjectCreated;
import io.spine.testing.server.blackbox.given.BbInitProcess;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static io.spine.base.Errors.causeOf;
import static io.spine.base.Identifier.newUuid;
import static io.spine.base.Identifier.pack;
import static io.spine.testing.server.blackbox.given.Given.someMessageId;

@DisplayName("`DiagnosticLog` should")
class DiagnosticLogTest extends DiagnosticLoggingTest {

    @Test
    @DisplayName("log `ConstraintViolated` event")
    void acceptConstraintViolated() {
        var entity = entity();
        DiagnosticLog.instance()
                     .on(ConstraintViolated.newBuilder()
                                 .setEntity(entity)
                                 .build());
        assertLogged(Identifier.toString(entity.getId()));
    }

    @Test
    @DisplayName("log `CannotDispatchDuplicateCommand` event")
    void acceptCannotDispatchDuplicateCommand() {
        var command = commandId();
        DiagnosticLog.instance()
                     .on(CannotDispatchDuplicateCommand.newBuilder()
                                 .setEntity(entity())
                                 .setDuplicateCommand(command)
                                 .build());
        assertLogged(command.getTypeName());
        assertLogged(command.asCommandId().getUuid());
    }

    @Test
    @DisplayName("log `CannotDispatchDuplicateEvent` event")
    void acceptCannotDispatchDuplicateEvent() {
        var event = eventId();
        DiagnosticLog.instance()
                     .on(CannotDispatchDuplicateEvent.newBuilder()
                                 .setEntity(entity())
                                 .setDuplicateEvent(event)
                                 .build());
        assertLogged(event.getTypeName());
        assertLogged(event.asEventId().getValue());
    }

    @Test
    @DisplayName("log `RoutingFailed` event")
    void acceptRoutingFailed() {
        var error = causeOf(new IllegalStateException("Test exception. Routing is fine."));
        DiagnosticLog.instance()
                     .on(RoutingFailed.newBuilder()
                                 .setError(error)
                                 .setHandledSignal(someMessageId())
                                 .setEntityType(EntityTypeName.newBuilder()
                                                        .setJavaClassName(
                                                                BbInitProcess.class.getName()))
                                 .build());
        assertLogged(error.getMessage());
    }

    @Nested
    @DisplayName("log the type name if an earlier version wrote a type URL of")
    class LogTypeName {

        @Test
        @DisplayName("an invalid entity")
        void ofInvalidEntity() {
            var entity = inEarlierForm(entity());
            DiagnosticLog.instance()
                         .on(ConstraintViolated.newBuilder()
                                     .setEntity(entity)
                                     .build());
            assertTypeNameLogged(Empty.class);
        }

        @Test
        @DisplayName("a duplicate command")
        void ofDuplicateCommand() {
            var command = inEarlierForm(commandId());
            DiagnosticLog.instance()
                         .on(CannotDispatchDuplicateCommand.newBuilder()
                                     .setEntity(entity())
                                     .setDuplicateCommand(command)
                                     .build());
            assertTypeNameLogged(BbCreateProject.class);
        }

        @Test
        @DisplayName("a duplicate event")
        void ofDuplicateEvent() {
            var event = inEarlierForm(eventId());
            DiagnosticLog.instance()
                         .on(CannotDispatchDuplicateEvent.newBuilder()
                                     .setEntity(entity())
                                     .setDuplicateEvent(event)
                                     .build());
            assertTypeNameLogged(BbProjectCreated.class);
        }

        @Test
        @DisplayName("a signal that was not routed")
        void ofNotRoutedSignal() {
            var signal = inEarlierForm(commandId());
            var error = causeOf(new IllegalStateException("Test exception. Routing is fine."));
            DiagnosticLog.instance()
                         .on(RoutingFailed.newBuilder()
                                     .setError(error)
                                     .setHandledSignal(signal)
                                     .setEntityType(EntityTypeName.newBuilder()
                                                            .setJavaClassName(
                                                                    BbInitProcess.class.getName()))
                                     .build());
            assertTypeNameLogged(BbCreateProject.class);
        }
    }

    private static MessageId commandId() {
        return MessageId.newBuilder()
                .setId(pack(CommandId.generate()))
                .setTypeName(TypeName.of(BbCreateProject.class).value())
                .build();
    }

    private static MessageId eventId() {
        return MessageId.newBuilder()
                .setId(pack(EventId.newBuilder()
                                   .setValue(newUuid())
                                   .build()))
                .setTypeName(TypeName.of(BbProjectCreated.class).value())
                .build();
    }

    @Override
    protected Logger logger() {
        return Logger.getLogger(DiagnosticLog.class.getName());
    }
}
