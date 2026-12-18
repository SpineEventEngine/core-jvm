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
import io.spine.base.AggregateState;
import io.spine.core.TenantId;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.tenant.TenantAwareRunner;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * A test repository that can load an aggregate by its ID and fail the test if the
 * aggregate with such ID is not found.
 *
 * @param <I>
 *         the type of aggregate identifiers
 * @param <A>
 *         the type of aggregates
 * @param <S>
 *         the type of aggregate state
 */
public class AbstractAggregateTestRepository<I,
                                             A extends Aggregate<I, S, ?>,
                                             S extends AggregateState<I>>
        extends AggregateRepository<I, A, S> {

    public A loadAggregate(I id) {
        var optional = find(id);
        if (optional.isEmpty()) {
            fail("Aggregate not found.");
        }
        return optional.get();
    }

    public A loadAggregate(TenantId tenantId, I id) {
        var runner = TenantAwareRunner.with(tenantId);
        var result = runner.evaluate(() -> loadAggregate(id));
        return result;
    }

    /** Exposes the event-history depth to the tests. */
    @VisibleForTesting
    public int getEventHistoryDepth() {
        return eventHistoryDepth();
    }

    /** Exposes the event-history depth setter to the tests. */
    @VisibleForTesting
    public void doSetEventHistoryDepth(int depth) {
        setEventHistoryDepth(depth);
    }
}
