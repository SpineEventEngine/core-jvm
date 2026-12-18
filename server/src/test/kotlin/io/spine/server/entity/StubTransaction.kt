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

package io.spine.server.entity

import io.spine.base.EntityState
import io.spine.validation.ValidatingBuilder

/**
 * Stub implementation of [Transaction] that behaves as told in the passed parameters.
 *
 * This class is deliberately not `internal` so that the Java-based
 * `TransactionalEntityJavaSpec` bridge test can construct it, which in turn injects
 * the transaction into the entity through the constructor of [Transaction].
 */
public class StubTransaction<I : Any,
                             E : TransactionalEntity<I, S, B>,
                             S : EntityState<I>,
                             B : ValidatingBuilder<S>>(
    entity: E,
    active: Boolean,
    stateChanged: Boolean
) : Transaction<I, E, S, B>(entity) {

    init {
        if (!active) {
            deactivate()
        }
        if (stateChanged) {
            markStateChanged()
        }
    }
}
