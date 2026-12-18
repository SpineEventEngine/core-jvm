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

package io.spine.server.bc.given;

import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.test.bc.BcProjectReport;
import io.spine.test.bc.ProjectId;
import io.spine.test.bc.event.BcProjectCreated;

public class ProjectReport
        extends Projection<ProjectId, BcProjectReport, BcProjectReport.Builder> {

    public ProjectReport(ProjectId id) {
        super(id);
    }

    @Subscribe
    @SuppressWarnings("unused")
    void on(BcProjectCreated event, EventContext context) {
        // Do nothing. We have the method so that there's one event class exposed
        // by the repository.
    }
}
