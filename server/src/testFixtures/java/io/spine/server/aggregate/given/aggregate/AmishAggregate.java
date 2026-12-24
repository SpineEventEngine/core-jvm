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

import io.spine.base.EventMessage;
import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.command.AggCancelProject;
import io.spine.test.aggregate.command.AggPauseProject;
import io.spine.test.aggregate.event.AggProjectPaused;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;
import static io.spine.server.aggregate.given.Given.EventMessage.projectCancelled;
import static io.spine.server.aggregate.given.Given.EventMessage.projectPaused;

/**
 * A test-only aggregate, that handles some commands fine, but does not change own state
 * in any of event appliers.
 *
 * <p>One might say, this aggregate sticks to its roots and denies changes. Hence the name.
 */
public class AmishAggregate extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    public AmishAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    AggProjectPaused handle(AggPauseProject cmd, CommandContext ctx) {
        var event = projectPaused(cmd.getProjectId());
        return event;
    }

    @Assign
    List<EventMessage> handle(AggCancelProject cmd, CommandContext ctx) {
        var firstPaused = projectPaused(cmd.getProjectId());
        var thenCancelled = projectCancelled(cmd.getProjectId());
        return newArrayList(firstPaused, thenCancelled);
    }
}
