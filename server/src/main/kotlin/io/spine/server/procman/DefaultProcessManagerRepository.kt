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

package io.spine.server.procman

import io.spine.base.ProcessManagerState
import io.spine.server.DefaultRepository
import io.spine.server.defaultRepositoryLogName
import io.spine.server.procman.model.ProcessManagerClass
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass

/**
 * Default implementation of `ProcessManagerRepository`.
 *
 * @param I The type of IDs of process managers.
 * @param P The type of process managers.
 * @param S The type of process manager state messages.
 * @param cls The class of process managers managed by this repository.
 * @see io.spine.server.DefaultRepository
 */
internal class DefaultProcessManagerRepository<I : Any,
                                               P : ProcessManager<I, S, *>,
                                               S : ProcessManagerState<I>>(
    cls: Class<P>
) : ProcessManagerRepository<I, P, S>(), DefaultRepository {

    private val modelClass: ProcessManagerClass<P> = asProcessManagerClass(cls)

    override fun entityModelClass(): ProcessManagerClass<P> = modelClass

    override fun toString(): String = defaultRepositoryLogName(entityModelClass())
}
