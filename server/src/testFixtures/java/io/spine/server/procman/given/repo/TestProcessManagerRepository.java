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

import io.spine.server.entity.rejection.StandardRejection;
import io.spine.server.procman.ProcessManagerRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.procman.Project;
import io.spine.test.procman.ProjectId;

import static io.spine.server.route.EventRoute.withId;

public final class TestProcessManagerRepository
        extends ProcessManagerRepository<ProjectId, TestProcessManager, Project> {

    private boolean configureCalled;

    @Override
    protected void setupEventRouting(EventRouting<ProjectId> routing) {
        super.setupEventRouting(routing);
        routing.route(StandardRejection.class,
                      (event, context) -> withId((ProjectId) event.entityId()));
    }

    @Override
    protected void configure(TestProcessManager processManager) {
        super.configure(processManager);
        configureCalled = true;
    }

    public boolean configureCalled() {
        return configureCalled;
    }

    public void clearConfigureCalledFlag() {
        configureCalled = false;
    }
}
