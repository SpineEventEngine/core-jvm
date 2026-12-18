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

package io.spine.server.aggregate.given.aggregate;

import com.google.common.collect.ImmutableList;
import io.spine.annotation.VisibleForTesting;
import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.core.Event;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.given.dispatch.AggregateMessageDispatcher;
import io.spine.server.command.Assign;
import io.spine.server.entity.rejection.StandardRejections;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.Status;
import io.spine.test.aggregate.command.AggAddTask;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.command.AggStartProject;
import io.spine.test.aggregate.event.AggProjectArchived;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggProjectDeleted;
import io.spine.test.aggregate.event.AggProjectStarted;
import io.spine.test.aggregate.event.AggTaskAdded;

import java.util.Iterator;
import java.util.List;

import static io.spine.server.aggregate.given.Given.EventMessage.projectCreated;
import static io.spine.server.aggregate.given.Given.EventMessage.projectStarted;
import static io.spine.server.aggregate.given.Given.EventMessage.taskAdded;
import static io.spine.server.aggregate.given.aggregate.AggregateTestEnv.env;

/**
 * An aggregate class with handlers and appliers.
 */
@SuppressWarnings({"PublicField", "WeakerAccess"}) /* For inspection in tests. */
public class TestAggregate
        extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    @VisibleForTesting
    public boolean createProjectCommandHandled = false;
    @VisibleForTesting
    public boolean addTaskCommandHandled = false;
    @VisibleForTesting
    public boolean startProjectCommandHandled = false;
    @VisibleForTesting
    public boolean projectCreatedEventApplied = false;
    @VisibleForTesting
    public boolean taskAddedEventApplied = false;
    @VisibleForTesting
    public boolean projectStartedEventApplied = false;
    @VisibleForTesting
    public boolean rejectionHandled = false;
    @VisibleForTesting
    public boolean rejectionWithCmdHandled = false;

    public TestAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    AggProjectCreated handle(AggCreateProject cmd, CommandContext ctx) {
        createProjectCommandHandled = true;
        var event = projectCreated(cmd.getProjectId(), cmd.getName());
        builder().setId(event.getProjectId())
                 .setStatus(Status.CREATED);
        projectCreatedEventApplied = true;
        return event;
    }

    @Assign
    AggTaskAdded handle(AggAddTask cmd) {
        addTaskCommandHandled = true;
        var event = taskAdded(cmd.getProjectId())
                    .toBuilder()
                    .setTask(cmd.getTask())
                    .build();
        taskAddedEventApplied = true;
        builder().addTask(event.getTask());
        return event;
    }

    @Assign
    List<AggProjectStarted> handle(AggStartProject cmd) {
        startProjectCommandHandled = true;
        var message = projectStarted(cmd.getProjectId());
        builder().setId(message.getProjectId())
                 .setStatus(Status.STARTED);
        projectStartedEventApplied = true;
        return ImmutableList.of(message);
    }

    @React
    AggProjectArchived on(AggProjectDeleted event) {
        var archived = AggProjectArchived
                .newBuilder()
                .setProjectId(event.getProjectId())
                .buildPartial();
        builder().setId(archived.getProjectId())
                 .setStatus(Status.CANCELLED);
        return archived;
    }

    @React
    NoReaction on(StandardRejections.CannotModifyDeletedEntity rejection, AggAddTask command) {
        rejectionWithCmdHandled = true;
        return noReaction();
    }

    @React
    NoReaction on(StandardRejections.CannotModifyDeletedEntity rejection) {
        rejectionHandled = true;
        return noReaction();
    }

    @VisibleForTesting
    public void dispatchCommands(Command... commands) {
        for (var cmd : commands) {
            AggregateMessageDispatcher.dispatchCommand(this, env(cmd));
        }
    }

    /** Reads up to {@code depth} most recent events of this aggregate, newest first. */
    @VisibleForTesting
    public Iterator<Event> readEventsBackward(int depth) {
        return eventHistoryBackward(depth);
    }
}
