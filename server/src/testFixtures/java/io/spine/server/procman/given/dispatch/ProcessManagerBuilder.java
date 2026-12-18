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

package io.spine.server.procman.given.dispatch;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.ProcessManagerState;
import io.spine.core.Version;
import io.spine.server.entity.EntityBuilder;
import io.spine.server.procman.ProcessManager;
import io.spine.validation.ValidatingBuilder;

/**
 * Utility class for building test instances of {@code ProcessManager}.
 *
 * @param <P>
 *         the type of process managers
 * @param <I>
 *         the type of process manager identifier
 * @param <S>
 *         the type of the process manager state
 */
@VisibleForTesting
public class ProcessManagerBuilder<P extends ProcessManager<I, S, B>,
                                   I,
                                   S extends ProcessManagerState<I>,
                                   B extends ValidatingBuilder<S>>
        extends EntityBuilder<P, I, S> {

    public static <P extends ProcessManager<I, S, B>,
                   I,
                   S extends ProcessManagerState<I>,
                   B extends ValidatingBuilder<S>>
    ProcessManagerBuilder<P, I, S, B> newInstance() {
        return new ProcessManagerBuilder<>();
    }

    @CanIgnoreReturnValue
    @Override
    public ProcessManagerBuilder<P, I, S, B> setResultClass(Class<P> entityClass) {
        super.setResultClass(entityClass);
        return this;
    }

    @Override
    protected void setState(P result, S state, Version version) {
        var transaction = new TestPmTransaction<>(result, state, version);
        transaction.commit();
    }
}
