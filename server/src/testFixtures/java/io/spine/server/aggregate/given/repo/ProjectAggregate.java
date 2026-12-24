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

package io.spine.server.aggregate.given.repo;

import io.spine.annotation.VisibleForTesting;
import io.spine.core.Event;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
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
import java.util.Optional;

/**
 * The main aggregate class for positive scenarios tests.
 */
public class ProjectAggregate
        extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    private ProjectAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    AggProjectCreated handle(AggCreateProject msg) {
        var event = AggProjectCreated.newBuilder()
                .setProjectId(msg.getProjectId())
                .setName(msg.getName())
                .build();
        builder().setId(event.getProjectId())
                 .setName(event.getName());
        return event;
    }

    @Assign
    AggTaskAdded handle(AggAddTask msg) {
        var event = AggTaskAdded.newBuilder()
                .setProjectId(msg.getProjectId())
                .setTask(msg.getTask())
                .build();
        builder().setId(event.getProjectId())
                 .addTask(event.getTask());
        return event;
    }

    @Assign
    AggProjectStarted handle(AggStartProject msg) {
        var event = AggProjectStarted.newBuilder()
                .setProjectId(msg.getProjectId())
                .build();
        builder().setStatus(Status.STARTED);
        return event;
    }

    /**
     * Emits {@link io.spine.test.aggregate.event.AggProjectArchived} if the event is from
     * the parent project.
     *
     * <p>Otherwise returns an empty iterable.
     */
    @React
    Optional<AggProjectArchived> on(AggProjectArchived event) {
        if (event.getChildProjectIdList()
                 .contains(id())) {
            var reaction = AggProjectArchived.newBuilder()
                    .setProjectId(id())
                    .build();
            archive();
            return Optional.of(reaction);
        } else {
            return Optional.empty();
        }
    }

    /**
     * Emits {@link io.spine.test.aggregate.event.AggProjectDeleted} if the event is from
     * the parent project.
     *
     * <p>Otherwise returns an empty iterable.
     */
    @React
    Optional<AggProjectDeleted> on(AggProjectDeleted event) {
        if (event.getChildProjectIdList()
                 .contains(id())) {
            var reaction = AggProjectDeleted.newBuilder()
                    .setProjectId(id())
                    .build();
            return Optional.of(reaction);
        } else {
            return Optional.empty();
        }
    }

    public final void archive() {
        setArchived(true);
    }

    /** Reads up to {@code depth} most recent events of this aggregate, newest first. */
    @VisibleForTesting
    public Iterator<Event> readEventsBackward(int depth) {
        return eventHistoryBackward(depth);
    }
}
