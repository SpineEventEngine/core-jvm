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

import io.spine.annotation.VisibleForTesting;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;

/**
 * Test environment repository for Aggregate tests.
 */
public class TestAggregateRepository
        extends AbstractAggregateTestRepository<ProjectId, TestAggregate, AggProject> {

    /** Enables the double-dispatch guard, exposing the protected opt-in for tests. */
    @VisibleForTesting
    public void enableGuard() {
        useDoubleDispatchGuard();
    }
}
