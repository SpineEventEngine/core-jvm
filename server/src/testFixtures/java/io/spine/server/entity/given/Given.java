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

package io.spine.server.entity.given;

import io.spine.base.AggregateState;
import io.spine.base.ProcessManagerState;
import io.spine.base.ProjectionState;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.given.dispatch.AggregateBuilder;
import io.spine.server.procman.ProcessManager;
import io.spine.server.procman.given.dispatch.ProcessManagerBuilder;
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.dispatch.ProjectionBuilder;
import io.spine.validation.ValidatingBuilder;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Utility class for building test objects.
 */
public class Given {

    /** Prevents instantiation of this utility class. */
    private Given() {
    }

    /**
     * Creates a dynamic builder for building an {@code Aggregate}.
     */
    public static <A extends Aggregate<I, S, ?>, I, S extends AggregateState<I>>
    AggregateBuilder<A, I, S> aggregateOfClass(Class<A> aggregateClass) {
        checkNotNull(aggregateClass);
        var result = new AggregateBuilder<A, I, S>();
        result.setResultClass(aggregateClass);
        return result;
    }

    /**
     * Creates a builder for a {@code Projection}.
     */
    public static <P extends Projection<I, S, B>,
                   I,
                   S extends ProjectionState<I>,
                   B extends ValidatingBuilder<S>>
    ProjectionBuilder<P, I, S, B> projectionOfClass(Class<P> projectionClass) {
        checkNotNull(projectionClass);
        var result = new ProjectionBuilder<P, I, S, B>();
        result.setResultClass(projectionClass);
        return result;
    }

    /**
     * Creates a builder for a {@code ProcessManager}.
     */
    public static <P extends ProcessManager<I, S, B>,
                   I,
                   S extends ProcessManagerState<I>,
                   B extends ValidatingBuilder<S>>
    ProcessManagerBuilder<P, I, S, B> processManagerOfClass(Class<P> pmClass) {
        checkNotNull(pmClass);
        ProcessManagerBuilder<P, I, S, B> result = ProcessManagerBuilder.newInstance();
        result.setResultClass(pmClass);
        return result;
    }
}
