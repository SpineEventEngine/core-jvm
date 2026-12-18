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

package io.spine.server.projection.given;

import io.spine.server.projection.ProjectionMigration;
import io.spine.test.projection.Project;
import io.spine.test.projection.ProjectId;
import io.spine.test.projection.Task;
import io.spine.test.projection.TaskId;

import static io.spine.base.Identifier.newUuid;
import static io.spine.test.projection.Project.Status.CREATED;

/**
 * Fills each field of the state of `TestProjection` with some random value.
 */
public final class RandomFillProjection
        extends ProjectionMigration<ProjectId, TestProjection, Project, Project.Builder> {

    @Override
    public Project apply(Project project) {
        var result = project.toBuilder()
                .setId(project.getId())
                .setName(newUuid())
                .setStatus(CREATED)
                .addTask(task())
                .build();
        return result;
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
