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

package io.spine.server.aggregate.given;

import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.command.Assign;
import io.spine.server.command.CommandHistory;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.command.AggAddTask;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.command.AggStartProject;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggProjectStarted;
import io.spine.test.aggregate.event.AggTaskAdded;

public final class AggregateCommandEndpointTestEnv {

    /** Prevent instantiation of this utility class. */
    private AggregateCommandEndpointTestEnv() {
    }

    public static class ProjectAggregate
            extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

        // Needs to be `static` to share the state updates in scope of the test.
        private static final CommandHistory commandsHandled = new CommandHistory();

        private ProjectAggregate(ProjectId id) {
            super(id);
        }

        public static void assertHandled(Command expected) {
            commandsHandled.assertHandled(expected);
        }

        public static void clearCommandsHandled() {
            commandsHandled.clear();
        }

        @Assign
        AggProjectCreated handle(AggCreateProject msg, CommandContext context) {
            commandsHandled.add(msg, context);
            var event = AggProjectCreated.newBuilder()
                                    .setProjectId(msg.getProjectId())
                                    .setName(msg.getName())
                                    .build();
            builder().setId(event.getProjectId())
                     .setName(event.getName());
            return event;
        }

        @Assign
        AggTaskAdded handle(AggAddTask msg, CommandContext context) {
            commandsHandled.add(msg, context);
            var event = AggTaskAdded.newBuilder()
                               .setProjectId(msg.getProjectId())
                               .build();
            builder().setId(event.getProjectId());
            return event;
        }

        @Assign
        AggProjectStarted handle(AggStartProject msg, CommandContext context) {
            commandsHandled.add(msg, context);
            return AggProjectStarted.newBuilder()
                                    .setProjectId(msg.getProjectId())
                                    .build();
        }
    }

    public static class ProjectAggregateRepository
            extends AggregateRepository<ProjectId, ProjectAggregate, AggProject> {
    }
}
