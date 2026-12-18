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

import io.spine.annotation.Experimental;
import io.spine.base.ProjectionState;
import io.spine.server.entity.Migration;
import io.spine.server.entity.Transaction;
import io.spine.validation.ValidatingBuilder;

/**
 * A {@link Migration} applied to a {@link Projection} instance.
 *
 * @param <I>
 *         the type of the identifiers of projections
 * @param <P>
 *         the type of projections
 * @param <S>
 *         the type of projection's state
 * @param <B>
 *         the type of the validating builders for the projection's state
 */
@Experimental
public abstract class ProjectionMigration<I,
                                          P extends Projection<I, S, B>,
                                          S extends ProjectionState<I>,
                                          B extends ValidatingBuilder<S>>
        extends Migration<I, P, S, B> {

    @Override
    @SuppressWarnings("unchecked") // Logically correct.
    protected Transaction<I, P, S, B> startTransaction(P entity) {
        var tx = (Transaction<I, P, S, B>) ProjectionTransaction.start(entity);
        return tx;
    }
}
