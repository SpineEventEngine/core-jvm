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

package io.spine.server.aggregate

import io.spine.base.AggregateState
import io.spine.server.DefaultRepository
import io.spine.server.aggregate.model.AggregateClass
import io.spine.server.aggregate.model.AggregateClass.asAggregateClass
import io.spine.server.defaultRepositoryLogName

/**
 * Default implementation of `AggregateRepository`.
 *
 * @param I The type of aggregate IDs.
 * @param A The type of the stored aggregate.
 * @param S The type of aggregate state.
 * @param cls The class of aggregates managed by this repository.
 * @see io.spine.server.DefaultRepository
 */
internal class DefaultAggregateRepository<I : Any,
                                          A : Aggregate<I, S, *>,
                                          S : AggregateState<I>>(
    cls: Class<A>
) : AggregateRepository<I, A, S>(), DefaultRepository {

    private val modelClass: AggregateClass<A> = asAggregateClass(cls)

    /**
     * Obtains the class of aggregates managed by this repository.
     */
    override fun entityModelClass(): AggregateClass<A> = modelClass

    override fun toString(): String = defaultRepositoryLogName(entityModelClass())
}
