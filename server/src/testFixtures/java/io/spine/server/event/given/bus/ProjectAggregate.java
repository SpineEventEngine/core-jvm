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

package io.spine.server.event.given.bus;

import com.google.common.collect.ImmutableList;
import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.event.EBProjectCreated;
import io.spine.test.event.EBTaskAdded;
import io.spine.test.event.Project;
import io.spine.test.event.ProjectId;
import io.spine.test.event.Task;
import io.spine.test.event.command.EBAddTasks;
import io.spine.test.event.command.EBCreateProject;

import java.util.List;

public final class ProjectAggregate extends Aggregate<ProjectId, Project, Project.Builder> {

    @Assign
    EBProjectCreated on(EBCreateProject command, CommandContext ctx) {
        var event = projectCreated(command.getProjectId());
        builder().setId(event.getProjectId())
                 .setStatus(Project.Status.CREATED);
        return event;
    }

    @Assign
    List<EBTaskAdded> on(EBAddTasks command, CommandContext ctx) {
        ImmutableList.Builder<EBTaskAdded> events = ImmutableList.builder();

        for (var task : command.getTaskList()) {
            var event = taskAdded(command.getProjectId(), task);
            builder().setId(event.getProjectId())
                     .addTask(event.getTask());
            events.add(event);
        }

        return events.build();
    }

    private static EBProjectCreated projectCreated(ProjectId projectId) {
        return EBProjectCreated.newBuilder()
                .setProjectId(projectId)
                .build();
    }

    private static EBTaskAdded taskAdded(ProjectId projectId, Task task) {
        return EBTaskAdded.newBuilder()
                .setProjectId(projectId)
                .setTask(task)
                .build();
    }
}
