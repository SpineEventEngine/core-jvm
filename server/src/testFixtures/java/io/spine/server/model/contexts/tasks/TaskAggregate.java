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

package io.spine.server.model.contexts.tasks;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.model.contexts.tasks.Task;
import io.spine.test.model.contexts.tasks.TaskId;
import io.spine.test.model.contexts.tasks.commands.CreateTask;
import io.spine.test.model.contexts.tasks.commands.RenameTask;
import io.spine.test.model.contexts.tasks.commands.TaskCreated;
import io.spine.test.model.contexts.tasks.commands.TaskRenamed;

final class TaskAggregate extends Aggregate<TaskId, Task, Task.Builder> {

    TaskAggregate(TaskId id) {
        super(id);
    }

    @Assign
    TaskCreated handle(CreateTask cmd) {
        var event = TaskCreated
                .newBuilder()
                .setId(cmd.getId())
                .setTask(Task.newBuilder()
                             .setId(cmd.getId())
                             .setName(cmd.getName())
                             .setDescription(cmd.getDescription()))
                .build();
        var task = event.getTask();
        builder()
                .setId(event.getId())
                .setName(task.getName())
                .setDescription(task.getDescription());
        return event;
    }

    @Assign
    TaskRenamed handle(RenameTask cmd) {
        var event = TaskRenamed.newBuilder()
                .setId(cmd.getId())
                .setNewName(cmd.getNewName())
                .build();
        builder().setName(event.getNewName());
        return event;
    }
}
