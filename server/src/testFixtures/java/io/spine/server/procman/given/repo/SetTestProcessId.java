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

package io.spine.server.procman.given.repo;

import io.spine.server.procman.ProcessManagerMigration;
import io.spine.test.procman.Project;
import io.spine.test.procman.ProjectId;

/**
 * Sets the {@code id_string} from the {@code id} field.
 */
public final class SetTestProcessId
        extends ProcessManagerMigration<ProjectId, TestProcessManager, Project, Project.Builder> {

    @Override
    public Project apply(Project project) {
        var id = id();
        var result = project
                .toBuilder()
                .setIdString(id.toString())
                .build();
        return result;
    }
}
