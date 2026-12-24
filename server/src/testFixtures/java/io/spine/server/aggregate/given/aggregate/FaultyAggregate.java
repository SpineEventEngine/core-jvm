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

import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.Status;
import io.spine.test.aggregate.command.AggAddTask;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggTaskAdded;

import static io.spine.server.aggregate.given.Given.EventMessage.projectCreated;
import static io.spine.server.aggregate.given.Given.EventMessage.taskAdded;

/**
 * The test environment class for checking raising and catching exceptions.
 */
public final class FaultyAggregate
        extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    public static final String BROKEN_HANDLER = "broken_handler";
    public static final String BROKEN_APPLIER = "broken_applier";

    private final boolean brokenHandler;
    private final boolean brokenApplier;

    public FaultyAggregate(ProjectId id, boolean brokenHandler, boolean brokenApplier) {
        super(id);
        this.brokenHandler = brokenHandler;
        this.brokenApplier = brokenApplier;
    }

    @Assign
    AggProjectCreated handle(AggCreateProject cmd, CommandContext ctx) {
        if (brokenHandler) {
            throw new IllegalStateException(BROKEN_HANDLER);
        }
        var event = projectCreated(cmd.getProjectId(), cmd.getName());
        if (brokenApplier) {
            throw new IllegalStateException(BROKEN_APPLIER);
        }
        builder().setStatus(Status.CREATED);
        return event;
    }

    @Assign
    AggTaskAdded handle(AggAddTask cmd) {
        var event = taskAdded(cmd.getProjectId());
        var id = state().getId();
        builder().setId(id);
        return event;
    }
}
