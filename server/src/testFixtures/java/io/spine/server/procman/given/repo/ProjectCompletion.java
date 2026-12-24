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

package io.spine.server.procman.given.repo;

import io.spine.server.command.Assign;
import io.spine.server.procman.ProcessManager;
import io.spine.server.procman.ProcessManagerRepository;
import io.spine.server.route.CommandRouting;
import io.spine.test.procman.ProcessId;
import io.spine.test.procman.ProcessState;
import io.spine.test.procman.ProjectId;
import io.spine.test.procman.command.PmCompleteProject;
import io.spine.test.procman.command.PmCreateProject;
import io.spine.test.procman.event.PmProjectCreated;

import static io.spine.testdata.Sample.builderForType;

/**
 * A test environment for testing
 * {@linkplain ProcessManagerRepository#setupCommandRouting(CommandRouting) custom command
 * routing setup}.
 *
 * @see Repository#setupCommandRouting(CommandRouting)
 */
public class ProjectCompletion
        extends ProcessManager<ProcessId, ProcessState, ProcessState.Builder> {

    @Assign
    PmProjectCreated handle(PmCompleteProject command) {
        PmProjectCreated.Builder event = builderForType(PmProjectCreated.class);
        return event.setProjectId(command.getProjectId())
                    .build();
    }

    public static class Repository
            extends ProcessManagerRepository<ProcessId, ProjectCompletion, ProcessState> {

        private boolean callbackCalled;

        @Override
        protected void setupCommandRouting(CommandRouting<ProcessId> routing) {
            super.setupCommandRouting(routing);
            routing.route(PmCreateProject.class,
                          (command, context) -> toProcessId(command.getProjectId()));
            this.callbackCalled = true;
        }

        private static ProcessId toProcessId(ProjectId projectId) {
            return ProcessId
                    .newBuilder()
                    .setUuid(projectId.getId())
                    .build();
        }

        public boolean callbackCalled() {
            return callbackCalled;
        }

    }
}
