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

package io.spine.server.bc.given;

import io.spine.server.command.Command;
import io.spine.server.procman.ProcessManager;
import io.spine.test.bc.ProjectCreation;
import io.spine.test.bc.ProjectId;
import io.spine.test.event.command.CreateProject;
import io.spine.test.event.command.StartProject;

public class ProjectCreationProcman
        extends ProcessManager<ProjectId, ProjectCreation, ProjectCreation.Builder> {

    protected ProjectCreationProcman(ProjectId id) {
        super(id);
    }

    @Command
    StartProject handle(CreateProject createProject) {
        return StartProject.newBuilder()
                           .build();
    }
}
