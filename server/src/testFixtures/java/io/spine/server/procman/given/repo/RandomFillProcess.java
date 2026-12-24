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

import io.spine.server.procman.ProcessManagerMigration;
import io.spine.test.procman.Project;
import io.spine.test.procman.ProjectId;
import io.spine.test.procman.Task;
import io.spine.test.procman.TaskId;

import static io.spine.base.Identifier.newUuid;
import static io.spine.test.procman.Project.Status.DONE;

/**
 * Fills the state of the migrated {@code ProcessManager} with some random values.
 */
public final class RandomFillProcess
        extends ProcessManagerMigration<ProjectId, TestProcessManager, Project, Project.Builder> {

    @Override
    public Project apply(Project project) {
        var newState = project
                .toBuilder()
                .setId(project.getId())
                .setName(newUuid())
                .setStatus(DONE)
                .addTask(task())
                .build();
        return newState;
    }

    private static Task task() {
        return Task.newBuilder()
                .setTaskId(taskId())
                .setTitle(newUuid())
                .setDescription(newUuid())
                .build();
    }

    private static TaskId taskId() {
        return TaskId.newBuilder()
                .setId(newUuid().hashCode())
                .build();
    }
}
