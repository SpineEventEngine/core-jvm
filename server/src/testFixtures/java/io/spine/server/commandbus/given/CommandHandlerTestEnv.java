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

package io.spine.server.commandbus.given;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import io.spine.base.EventMessage;
import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.logging.WithLogging;
import io.spine.server.command.AbstractAssignee;
import io.spine.server.command.Assign;
import io.spine.server.command.CommandHistory;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcher;
import io.spine.server.tuple.Pair;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.test.commandbus.ProjectId;
import io.spine.test.commandbus.command.CmdBusAddTask;
import io.spine.test.commandbus.command.CmdBusCreateProject;
import io.spine.test.commandbus.command.CmdBusCreateTask;
import io.spine.test.commandbus.command.CmdBusStartProject;
import io.spine.test.commandbus.event.CmdBusProjectCreated;
import io.spine.test.commandbus.event.CmdBusProjectStarted;
import io.spine.test.commandbus.event.CmdBusTaskAdded;
import io.spine.test.commandbus.event.CmdBusTaskAssigned;
import io.spine.test.commandbus.event.CmdBusTaskStarted;

import java.util.List;
import java.util.Optional;

import static com.google.common.collect.Lists.newLinkedList;
import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;

public class CommandHandlerTestEnv {

    /** Prevents instantiation of this utility class. */
    private CommandHandlerTestEnv() {
    }

    public static final class EventCatcher implements EventDispatcher {

        private final List<EventEnvelope> dispatched = newLinkedList();

        @Override
        public ImmutableSet<EventClass> messageClasses() {
            return EventClass.setOf(
                    CmdBusProjectStarted.class,
                    CmdBusTaskAssigned.class,
                    CmdBusTaskStarted.class
            );
        }

        @Override
        public boolean takesEventsOfOtherContexts() {
            return false;
        }

        @Override
        public DispatchOutcome dispatch(EventEnvelope event) {
            dispatched.add(event);
            return successfulOutcome(event);
        }

        public List<EventEnvelope> dispatched() {
            return ImmutableList.copyOf(dispatched);
        }
    }

    public static class TestCommandAssignee extends AbstractAssignee implements WithLogging {

        private final ImmutableList<EventMessage> eventsOnStartProjectCmd =
                createEventsOnStartProjectCmd();

        private final CommandHistory commandsHandled = new CommandHistory();

        public void assertHandled(Command expected) {
            commandsHandled.assertHandled(expected);
        }

        @SuppressWarnings("CheckReturnValue")
        // Can ignore the returned ID of the command handler in these tests.
        public void handle(Command cmd) {
            var commandEnvelope = CommandEnvelope.of(cmd);
            dispatch(commandEnvelope);
        }

        public ImmutableList<EventMessage> getEventsOnStartProjectCmd() {
            return eventsOnStartProjectCmd;
        }

        @Assign
        CmdBusProjectCreated handle(CmdBusCreateProject msg, CommandContext context) {
            commandsHandled.add(msg, context);
            return CmdBusProjectCreated.newBuilder()
                    .setProjectId(msg.getProjectId())
                    .build();
        }

        @Assign
        CmdBusTaskAdded handle(CmdBusAddTask msg, CommandContext context) {
            commandsHandled.add(msg, context);
            return CmdBusTaskAdded.newBuilder()
                    .setProjectId(msg.getProjectId())
                    .build();
        }

        @Assign
        List<EventMessage> handle(CmdBusStartProject msg, CommandContext context) {
            commandsHandled.add(msg, context);
            return eventsOnStartProjectCmd;
        }

        @Assign
        Pair<CmdBusTaskAssigned, Optional<CmdBusTaskStarted>>
        handle(CmdBusCreateTask msg, CommandContext context) {
            commandsHandled.add(msg, context);
            return createEventsOnCreateTaskCmd(msg);
        }

        private ImmutableList<EventMessage> createEventsOnStartProjectCmd() {
            var id = ProjectId.newBuilder()
                    .setId(id())
                    .build();
            var startedEvent = CmdBusProjectStarted.newBuilder()
                    .setProjectId(id)
                    .build();
            var startedAgainEvent = CmdBusProjectStarted.newBuilder()
                    .setProjectId(id)
                    .build();
            return ImmutableList.of(startedEvent, startedAgainEvent);
        }

        private static Pair<CmdBusTaskAssigned, Optional<CmdBusTaskStarted>>
        createEventsOnCreateTaskCmd(CmdBusCreateTask msg) {
            var taskId = msg.getTaskId();
            var cmdTaskAssigned = CmdBusTaskAssigned.newBuilder()
                    .setTaskId(taskId)
                    .build();
            var cmdTaskStarted = msg.getStart()
                                 ? CmdBusTaskStarted.newBuilder()
                                         .setTaskId(taskId)
                                         .build()
                                 : null;
            return Pair.withNullable(cmdTaskAssigned, cmdTaskStarted);
        }
    }
}
