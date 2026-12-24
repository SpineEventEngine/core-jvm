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

package io.spine.server.projection.given.dispatch;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.ProjectionState;
import io.spine.core.Version;
import io.spine.server.entity.EntityBuilder;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionTransaction;
import io.spine.validation.ValidatingBuilder;

/**
 * Utility class for building test {@code Projection}s.
 *
 * @param <P>
 *         the type of the projection to build
 * @param <I>
 *         the type of projection IDs
 * @param <S>
 *         the type of the projection state
 */
@VisibleForTesting
public class ProjectionBuilder<P extends Projection<I, S, B>,
                               I,
                               S extends ProjectionState<I>,
                               B extends ValidatingBuilder<S>>
        extends EntityBuilder<P, I, S> {

    /** Creates a new instance. */
    public ProjectionBuilder() {
        super();
        // Have the constructor for easier location of usages.
    }

    @CanIgnoreReturnValue
    @Override
    public ProjectionBuilder<P, I, S, B> setResultClass(Class<P> entityClass) {
        super.setResultClass(entityClass);
        return this;
    }

    @Override
    protected void setState(P result, S state, Version version) {
        var transaction = new TestProjectionTransaction(result, state, version);
        transaction.commit();
    }

    /**
     * A test-only implementation of an {@link ProjectionTransaction} that sets the given
     * {@code state} and {@code version} as a starting point for the transaction.
     */
    private final class TestProjectionTransaction extends ProjectionTransaction<I, S, B> {

        private TestProjectionTransaction(Projection<I, S, B> projection,
                                          S state,
                                          Version version) {
            super(projection, state, version);
        }
    }
}
