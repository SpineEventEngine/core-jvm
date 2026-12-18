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

package io.spine.server.projection.migration;

import io.spine.annotation.Experimental;
import io.spine.base.ProjectionState;
import io.spine.server.entity.Migration;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionMigration;
import io.spine.validation.ValidatingBuilder;

/**
 * A migration operation that physically deletes the projection's entity record from the
 * {@linkplain io.spine.server.storage.RecordStorage storage}.
 *
 * <p>Depending on the actual storage implementation, this operation may be irreversible, so it
 * should be used in the client code with care.
 *
 * @param <I>
 *         the type of the identifiers of projections
 * @param <P>
 *         the type of projections
 * @param <S>
 *         the type of projection's state
 * @param <B>
 *         the type of the validating builders for the projection's state
 * @see io.spine.server.entity.RecordBasedRepository#applyMigration(Object, Migration)
 */
@Experimental
public final class RemoveProjectionFromStorage<I,
                                               P extends Projection<I, S, B>,
                                               S extends ProjectionState<I>,
                                               B extends ValidatingBuilder<S>>
        extends ProjectionMigration<I, P, S, B> {

    @Override
    public S apply(S s) {
        removeFromStorage();
        return s;
    }
}
