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

package io.spine.server.aggregate.given.dispatch;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.AggregateState;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.aggregate.AggregateTestSupport;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.entity.EntityLifecycle;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.EventEnvelope;
import io.spine.testing.server.NoOpLifecycle;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A test utility to dispatch commands to an {@code Aggregate} in test purposes.
 */
@VisibleForTesting
public class AggregateMessageDispatcher {

    /** Prevents instantiation of this utility class. */
    private AggregateMessageDispatcher() {
    }

    /**
     * Dispatches the {@linkplain CommandEnvelope command envelope} and applies the resulting events
     * to the given {@code Aggregate}.
     *
     * @return the list of event messages.
     */
    @CanIgnoreReturnValue
    public static
    DispatchOutcome dispatchCommand(Aggregate<?, ?, ?> aggregate, CommandEnvelope command) {
        checkNotNull(aggregate);
        checkNotNull(command);
        return AggregateTestSupport
                .dispatchCommand(new TestAggregateRepository<>(), aggregate, command);
    }

    /**
     * Dispatches the {@linkplain CommandEnvelope command envelope} and applies the resulting events
     * to the given {@code Aggregate}.
     *
     * @return the list of event messages.
     */
    @CanIgnoreReturnValue
    public static <I, A extends Aggregate<I, S, ?>, S extends AggregateState<I>>
    DispatchOutcome dispatchCommand(A aggregate,
                                    AggregateRepository<I, A, S> repository,
                                    CommandEnvelope command) {
        checkNotNull(aggregate);
        checkNotNull(command);
        return AggregateTestSupport.dispatchCommand(repository, aggregate, command);
    }

    /**
     * Dispatches the command and applies the resulting events
     * to the given {@code Aggregate}.
     *
     * @return the list of event messages.
     */
    @CanIgnoreReturnValue
    public static
    DispatchOutcome dispatchCommand(Aggregate<?, ?, ?> aggregate, Command command) {
        checkNotNull(aggregate);
        checkNotNull(command);
        var ce = CommandEnvelope.of(command);
        return AggregateTestSupport
                .dispatchCommand(new TestAggregateRepository<>(), aggregate, ce);
    }

    /**
     * Dispatches the {@linkplain EventEnvelope event envelope} and applies the resulting events
     * to the given {@code Aggregate}.
     *
     * @return the list of event messages.
     */
    @CanIgnoreReturnValue
    public static
    DispatchOutcome dispatchEvent(Aggregate<?, ?, ?> aggregate, EventEnvelope event) {
        checkNotNull(aggregate);
        checkNotNull(event);
        return AggregateTestSupport
                .dispatchEvent(new TestAggregateRepository<>(), aggregate, event);
    }

    /**
     * Dispatches the event and applies the resulting events
     * to the given {@code Aggregate}.
     *
     * @return the list of event messages.
     */
    @CanIgnoreReturnValue
    public static
    DispatchOutcome dispatchEvent(Aggregate<?, ?, ?> aggregate, Event event) {
        checkNotNull(aggregate);
        checkNotNull(event);
        var env = EventEnvelope.of(event);
        return AggregateTestSupport.dispatchEvent(new TestAggregateRepository<>(), aggregate, env);
    }

    /**
     * Test-only aggregate repository that uses {@linkplain NoOpLifecycle NO-OP entity lifecycle}.
     */
    private static class TestAggregateRepository<I,
                                                 A extends Aggregate<I, S, ?>,
                                                 S extends AggregateState<I>>
            extends AggregateRepository<I, A, S> {

        @Override
        public EntityLifecycle lifecycleOf(I id) {
            return NoOpLifecycle.instance();
        }
    }
}
