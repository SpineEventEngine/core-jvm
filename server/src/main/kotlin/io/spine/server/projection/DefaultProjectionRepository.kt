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

package io.spine.server.projection

import io.spine.base.ProjectionState
import io.spine.server.DefaultRepository
import io.spine.server.defaultRepositoryLogName
import io.spine.server.projection.model.ProjectionClass
import io.spine.server.projection.model.ProjectionClass.asProjectionClass

/**
 * Default implementation of `ProjectionRepository`.
 *
 * @param I The type of IDs of projections.
 * @param P The type of projections.
 * @param S The type of projection state messages.
 * @param cls The class of projections managed by this repository.
 * @see io.spine.server.DefaultRepository
 */
internal class DefaultProjectionRepository<I : Any,
                                           P : Projection<I, S, *>,
                                           S : ProjectionState<I>>(
    cls: Class<P>
) : ProjectionRepository<I, P, S>(), DefaultRepository {

    private val modelClass: ProjectionClass<P> = asProjectionClass(cls)

    override fun entityModelClass(): ProjectionClass<P> = modelClass

    override fun toString(): String = defaultRepositoryLogName(entityModelClass())
}
