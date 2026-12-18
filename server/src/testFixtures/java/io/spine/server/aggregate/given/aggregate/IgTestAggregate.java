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

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.event.React;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.Status;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.command.AggStartProject;
import io.spine.test.aggregate.event.AggProjectArchived;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggProjectPaused;
import io.spine.test.aggregate.event.AggProjectStarted;
import io.spine.test.aggregate.event.AggTaskStarted;

import java.util.Optional;

import static io.spine.server.aggregate.given.Given.EventMessage.projectCreated;
import static io.spine.server.aggregate.given.Given.EventMessage.projectStarted;

/**
 * An aggregate class for {@code DoubleDispatchGuardSpec}.
 */
public class IgTestAggregate
        extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    public IgTestAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    AggProjectCreated handle(AggCreateProject cmd) {
        var event = projectCreated(cmd.getProjectId(),
                                   cmd.getName());
        builder()
                .setId(event.getProjectId())
                .setStatus(Status.CREATED);
        return event;
    }

    @Assign
    AggProjectStarted handle(AggStartProject cmd) {
        var message = projectStarted(cmd.getProjectId());
        builder()
                .setId(message.getProjectId())
                .setStatus(Status.STARTED);
        return message;
    }

    @React
    Optional<AggProjectStarted> reactOn(AggTaskStarted event) {
        if (state().getStatus() == Status.CREATED) {
            var started = projectStarted(id());
            builder()
                    .setId(started.getProjectId())
                    .setStatus(Status.STARTED);
            return Optional.of(started);
        } else {
            return Optional.empty();
        }
    }

    @React
    AggProjectArchived reactOn(AggProjectPaused event) {
        var archived = AggProjectArchived
                .newBuilder()
                .setProjectId(event.getProjectId())
                .build();
        setArchived(true);
        return archived;
    }
}
