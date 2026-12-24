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

package io.spine.server.procman.migration;

import io.spine.annotation.Experimental;
import io.spine.base.ProcessManagerState;
import io.spine.server.entity.Migration;
import io.spine.server.procman.ProcessManager;
import io.spine.server.procman.ProcessManagerMigration;
import io.spine.validation.ValidatingBuilder;

/**
 * A migration operation that physically deletes the entity record from the
 * {@linkplain io.spine.server.storage.RecordStorage storage}.
 *
 * <p>Depending on the actual storage implementation, this operation may be irreversible, so it
 * should be used in the client code with care.
 *
 * @param <I>
 *         the type of the process manager identifiers
 * @param <P>
 *         the type of the process managers
 * @param <S>
 *         the type of process manager's state
 * @param <B>
 *         the type of the validating builders for the state
 * @see io.spine.server.entity.RecordBasedRepository#applyMigration(Object, Migration)
 */
@Experimental
public final class RemovePmFromStorage<I,
                                       P extends ProcessManager<I, S, B>,
                                       S extends ProcessManagerState<I>,
                                       B extends ValidatingBuilder<S>>
        extends ProcessManagerMigration<I, P, S, B> {

    @Override
    public S apply(S s) {
        removeFromStorage();
        return s;
    }
}
