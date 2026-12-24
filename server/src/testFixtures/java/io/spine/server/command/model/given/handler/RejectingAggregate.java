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

package io.spine.server.command.model.given.handler;

import io.spine.base.Identifier;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.entity.rejection.EntityAlreadyArchived;
import io.spine.test.reflect.Project;
import io.spine.test.reflect.ProjectId;
import io.spine.test.reflect.command.RefCreateProject;
import io.spine.test.reflect.event.RefProjectCreated;

/**
 * An aggregate that always rejects the passed command.
 */
public class RejectingAggregate extends Aggregate<ProjectId, Project, Project.Builder> {
    public RejectingAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    RefProjectCreated on(RefCreateProject cmd) throws EntityAlreadyArchived {
        throw EntityAlreadyArchived
                .newBuilder()
                .setEntityId(Identifier.pack(cmd.getProjectId()))
                .build();
    }
}
