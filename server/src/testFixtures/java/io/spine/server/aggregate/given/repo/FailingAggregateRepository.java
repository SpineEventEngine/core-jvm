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

package io.spine.server.aggregate.given.repo;

import com.google.common.collect.ImmutableSet;
import io.spine.base.CommandMessage;
import io.spine.base.EventMessage;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.route.CommandRouting;
import io.spine.server.route.EventRouting;
import io.spine.server.test.shared.LongIdAggregate;
import io.spine.test.aggregate.number.FloatEncountered;
import io.spine.test.aggregate.number.RejectNegativeInt;

/**
 * The repository of {@link io.spine.server.aggregate.given.repo.FailingAggregate}s.
 */
public final class FailingAggregateRepository
        extends AggregateRepository<Long, FailingAggregate, LongIdAggregate> {

    @Override
    protected void setupCommandRouting(CommandRouting<Long> routing) {
        super.setupCommandRouting(routing);
        routing.replaceDefault((msg, ctx) -> byAbsoluteValueOf(msg));
    }

    /**
     * Defines a routing function that takes absolute value as ID.
     */
    private static long byAbsoluteValueOf(CommandMessage message) {
        if (message instanceof RejectNegativeInt event) {
            return Math.abs(event.getNumber());
        }
        return 0L;
    }

    @Override
    protected void setupEventRouting(EventRouting<Long> routing) {
        super.setupEventRouting(routing);
        routing.replaceDefault((message, context) -> newDefaultRouteFor(message));
    }

    /**
     * Returns several entity identifiers to check error isolation.
     *
     * @see io.spine.server.aggregate.given.repo.FailingAggregate#on(io.spine.test.aggregate.number.FloatEncountered)
     */
    private static ImmutableSet<Long> newDefaultRouteFor(EventMessage message) {
        if (message instanceof FloatEncountered fe) {
            var absValue = FailingAggregate.toId(fe);
            return ImmutableSet.of(absValue, absValue + 100, absValue + 200);
        }
        return ImmutableSet.of(1L, 2L);
    }
}
