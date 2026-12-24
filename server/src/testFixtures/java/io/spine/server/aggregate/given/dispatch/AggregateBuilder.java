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
import io.spine.core.Version;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.entity.EntityBuilder;
import io.spine.server.entity.TestTransaction;

/**
 * Utility class for building aggregates for tests.
 *
 * @param <A>
 *         the type of the aggregate to build
 * @param <I>
 *         the type of aggregate IDs
 * @param <S>
 *         the type of the aggregate state
 */
@VisibleForTesting
public class AggregateBuilder<A extends Aggregate<I, S, ?>,
                              I,
                              S extends AggregateState<I>>
        extends EntityBuilder<A, I, S> {

    public AggregateBuilder() {
        super();
        // Have the constructor for easier location of usages.
    }

    @Override
    @CanIgnoreReturnValue
    public AggregateBuilder<A, I, S> setResultClass(Class<A> entityClass) {
        super.setResultClass(entityClass);
        return this;
    }

    @Override
    protected void setState(A result, S state, Version version) {
        TestTransaction.injectState(result, state, version);
    }
}
