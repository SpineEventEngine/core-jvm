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

import io.spine.server.route.EventRouting;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.event.AggProjectPaused;
import io.spine.test.aggregate.event.AggTaskStarted;

/**
 * Test environment repository for {@code DoubleDispatchGuardSpec}.
 */
public final class IgTestAggregateRepository
        extends AbstractAggregateTestRepository<ProjectId, IgTestAggregate, AggProject> {

    @Override
    protected void setupEventRouting(EventRouting<ProjectId> routing) {
        super.setupEventRouting(routing);
        routing.unicast(AggTaskStarted.class, AggTaskStarted::getProjectId)
               .unicast(AggProjectPaused.class, AggProjectPaused::getProjectId);
    }
}
