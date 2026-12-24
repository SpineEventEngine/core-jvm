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

package io.spine.testing.server.blackbox.given;

import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.route.EventRouting;
import io.spine.testing.server.blackbox.BbProject;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.event.BbUserDeleted;

import java.util.HashSet;

public final class BbProjectRepository
        extends AggregateRepository<BbProjectId, BbProjectAggregate, BbProject> {

    @Override
    protected void setupEventRouting(EventRouting<BbProjectId> routing) {
        super.setupEventRouting(routing);
        routing.route(BbUserDeleted.class,
                      (event, context) -> new HashSet<>(event.getProjectList()));
    }
}
