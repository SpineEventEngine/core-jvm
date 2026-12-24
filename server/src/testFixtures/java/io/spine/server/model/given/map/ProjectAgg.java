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

package io.spine.server.model.given.map;

import io.spine.model.contexts.projects.Project;
import io.spine.model.contexts.projects.ProjectId;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigStartProject;
import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigProjectStarted;
import io.spine.model.contexts.projects.rejection.SigProjectAlreadyCompleted;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;

/**
 * A test aggregate that throws {@link SigProjectAlreadyCompleted} rejection for any
 * handled command.
 */
public final class ProjectAgg extends Aggregate<ProjectId, Project, Project.Builder> {

    @Assign
    @SuppressWarnings("DoNotCallSuggester") // Does not apply to this test env. class
    SigProjectStarted handle(SigStartProject c) throws SigProjectAlreadyCompleted {
        throw SigProjectAlreadyCompleted
                .newBuilder()
                .setProject(c.getId())
                .build();
    }

    @Assign
    @SuppressWarnings("DoNotCallSuggester") // Does not apply to this test env. class
    SigProjectCreated handle(SigCreateProject c) throws SigProjectAlreadyCompleted {
        throw SigProjectAlreadyCompleted
                .newBuilder()
                .setProject(c.getId())
                .build();
    }
}
