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

package io.spine.server.projection;

import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.ProjectionState;
import io.spine.core.Version;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.entity.EventPlayingTransaction;
import io.spine.server.entity.VersionIncrement;
import io.spine.server.type.EventEnvelope;
import io.spine.validation.ValidatingBuilder;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A transaction, within which {@linkplain Projection projection instances} are modified.
 *
 * @param <I>
 *         the type of projection IDs
 * @param <S>
 *         the type of projection state
 * @param <B>
 *         the type of a {@code ValidatingBuilder} for the projection state
 */
@Internal
public class ProjectionTransaction<I,
                                   S extends ProjectionState<I>,
                                   B extends ValidatingBuilder<S>>
        extends EventPlayingTransaction<I, Projection<I, S, B>, S, B> {

    @VisibleForTesting
    ProjectionTransaction(Projection<I, S, B> projection) {
        super(projection);
    }

    @VisibleForTesting
    protected ProjectionTransaction(Projection<I, S, B> projection, S state, Version version) {
        super(projection, state, version);
    }

    /**
     * Creates a new transaction for a given {@code projection}.
     *
     * @param projection the {@code Projection} instance to start the transaction for.
     * @return the new transaction instance
     */
    protected static <I,
                      S extends ProjectionState<I>,
                      B extends ValidatingBuilder<S>>
    ProjectionTransaction<I, S, B> start(Projection<I, S, B> projection) {
        checkNotNull(projection);
        var tx = new ProjectionTransaction<>(projection);
        return tx;
    }

    @Override
    protected DispatchOutcome dispatch(Projection<I, S, B> projection, EventEnvelope event) {
        return projection.apply(event);
    }

    @Override
    protected VersionIncrement createVersionIncrement(EventEnvelope ignored) {
        return VersionIncrement.sequentially(this);
    }
}
