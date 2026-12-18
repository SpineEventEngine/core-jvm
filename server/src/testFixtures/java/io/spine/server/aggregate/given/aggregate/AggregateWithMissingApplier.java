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
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.event.AggProjectCreated;

import static io.spine.server.aggregate.given.Given.EventMessage.projectCreated;

/**
 * The test environment class for test of missing command handler or missing event applier.
 */
public class AggregateWithMissingApplier
        extends Aggregate<ProjectId, AggProject, AggProject.Builder> {

    private boolean handled = false;

    public AggregateWithMissingApplier(ProjectId id) {
        super(id);
    }

    /** There is no event applier for ProjectCreated event (intentionally). */
    @Assign
    AggProjectCreated handle(AggCreateProject cmd, CommandContext ctx) {
        handled = true;
        return projectCreated(cmd.getProjectId(), cmd.getName());
    }

    public boolean commandHandled() {
        return handled;
    }
}
