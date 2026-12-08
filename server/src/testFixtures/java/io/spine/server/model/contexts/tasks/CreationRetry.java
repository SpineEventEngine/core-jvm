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

import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.test.model.contexts.tasks.TaskId;
import io.spine.test.model.contexts.tasks.commands.CreateTask;
import io.spine.test.model.contexts.tasks.rejections.TaskRejections;

import java.util.HashSet;
import java.util.Set;

/**
 * A commander that retries the task creation if it fails.
 */
public final class CreationRetry extends AbstractCommander {

    private static final Set<TaskId> rejectedTasks = new HashSet<>();

    @Command
    CreateTask on(TaskRejections.TaskAlreadyExists rejection) {
        var id = TaskId.generate();
        rejectedTasks.add(rejection.getId());
        return CreateTask.newBuilder()
                .setId(id)
                .setName(rejection.getName())
                .setDescription(rejection.getDescription())
                .build();
    }

    public static boolean retried(TaskId id) {
        return rejectedTasks.contains(id);
    }
}
