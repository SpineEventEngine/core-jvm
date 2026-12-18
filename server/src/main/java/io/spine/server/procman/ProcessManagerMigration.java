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

package io.spine.server.procman;

import io.spine.annotation.Experimental;
import io.spine.base.ProcessManagerState;
import io.spine.server.entity.Migration;
import io.spine.server.entity.Transaction;
import io.spine.validation.ValidatingBuilder;

/**
 * A {@link Migration} applied to a {@link ProcessManager} instance.
 *
 * @param <I>
 *         the type of process manager identifiers
 * @param <P>
 *         the type of process managers
 * @param <S>
 *         the type of the state of the migrated process managers
 * @param <B>
 *         the type of validation builders for the process manager's state
 */
@Experimental
public abstract class ProcessManagerMigration<I,
                                              P extends ProcessManager<I, S, B>,
                                              S extends ProcessManagerState<I>,
                                              B extends ValidatingBuilder<S>>
        extends Migration<I, P, S, B> {

    @SuppressWarnings("unchecked") // Logically correct.
    @Override
    protected Transaction<I, P, S, B> startTransaction(P entity) {
        var tx = (Transaction<I, P, S, B>) new PmTransaction<>(entity);
        return tx;
    }
}
