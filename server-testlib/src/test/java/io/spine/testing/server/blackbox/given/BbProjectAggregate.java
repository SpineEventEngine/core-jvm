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

package io.spine.testing.server.blackbox.given;

import io.spine.core.CommandContext;
import io.spine.core.UserId;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.event.React;
import io.spine.testing.server.blackbox.BbProject;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.command.BbAddTask;
import io.spine.testing.server.blackbox.command.BbAssignProject;
import io.spine.testing.server.blackbox.command.BbAssignSelf;
import io.spine.testing.server.blackbox.command.BbCreateProject;
import io.spine.testing.server.blackbox.command.BbStartProject;
import io.spine.testing.server.blackbox.event.BbAssigneeAdded;
import io.spine.testing.server.blackbox.event.BbAssigneeRemoved;
import io.spine.testing.server.blackbox.event.BbProjectCreated;
import io.spine.testing.server.blackbox.event.BbProjectStarted;
import io.spine.testing.server.blackbox.event.BbTaskAdded;
import io.spine.testing.server.blackbox.event.BbUserDeleted;
import io.spine.testing.server.blackbox.rejection.BbProjectAlreadyStarted;
import io.spine.testing.server.blackbox.rejection.BbTaskCreatedInCompletedProject;

import java.util.Optional;

import static io.spine.testing.server.blackbox.BbProject.Status.COMPLETED;
import static io.spine.testing.server.blackbox.BbProject.Status.CREATED;
import static io.spine.testing.server.blackbox.BbProject.Status.STARTED;
import static java.util.Optional.empty;

final class BbProjectAggregate extends Aggregate<BbProjectId, BbProject, BbProject.Builder> {

    @Assign
    BbProjectCreated handle(BbCreateProject command) {
        var event = BbProjectCreated.newBuilder()
                .setProjectId(command.getProjectId())
                .build();
        builder().setId(event.getProjectId())
                 .setStatus(CREATED);
        return event;
    }

    @Assign
    BbProjectStarted handle(BbStartProject command) throws BbProjectAlreadyStarted {
        var projectId = command.getProjectId();
        if (state().getStatus() != CREATED) {
            throw BbProjectAlreadyStarted.newBuilder()
                    .setProjectId(projectId)
                    .build();
        }
        var event = BbProjectStarted.newBuilder()
                .setProjectId(projectId)
                .build();
        builder().setStatus(STARTED);
        return event;
    }

    @Assign
    BbTaskAdded handle(BbAddTask command) throws BbTaskCreatedInCompletedProject {
        var projectId = command.getProjectId();
        var task = command.getTask();
        if (state().getStatus() == COMPLETED) {
            throw BbTaskCreatedInCompletedProject.newBuilder()
                    .setProjectId(projectId)
                    .setTask(task)
                    .build();
        }
        var event = BbTaskAdded.newBuilder()
                .setProjectId(projectId)
                .setTask(task)
                .build();
        builder().addTask(event.getTask());
        return event;
    }

    @Assign
    BbAssigneeAdded handle(BbAssignProject command) {
        var event = BbAssigneeAdded.newBuilder()
                .setId(id())
                .setUserId(command.getUserId())
                .build();
        builder().addAssignee(event.getUserId());
        return event;
    }

    @Assign
    BbAssigneeAdded handle(BbAssignSelf command, CommandContext context) {
        var assignee = context.actor();
        var event = BbAssigneeAdded.newBuilder()
                .setId(id())
                .setUserId(assignee)
                .build();
        builder().addAssignee(event.getUserId());
        return event;
    }

    @React
    Optional<BbAssigneeRemoved> on(BbUserDeleted event) {
        var assignees = state().getAssigneeList();
        var user = event.getId();
        if (!assignees.contains(user)) {
            return empty();
        }
        var removed = userUnassigned(user);
        var builder = builder();
        var index = builder.getAssigneeList().indexOf(removed.getUserId());
        builder.removeAssignee(index);
        return Optional.of(removed);
    }

    private BbAssigneeRemoved userUnassigned(UserId user) {
        return BbAssigneeRemoved.newBuilder()
                .setId(id())
                .setUserId(user)
                .build();
    }
}
