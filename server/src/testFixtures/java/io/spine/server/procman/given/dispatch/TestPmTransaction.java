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

import io.spine.base.ProcessManagerState;
import io.spine.core.Version;
import io.spine.server.procman.PmTransaction;
import io.spine.server.procman.ProcessManager;
import io.spine.validation.ValidatingBuilder;

/**
 * A test-only implementation of a {@link PmTransaction} that can set the given
 * {@code state} and {@code version} as a starting point for the transaction.
 */
final class TestPmTransaction<I, S extends ProcessManagerState<I>, B extends ValidatingBuilder<S>>
        extends PmTransaction<I, S, B> {

    TestPmTransaction(ProcessManager<I, S, B> processManager) {
        super(processManager);
    }

    TestPmTransaction(ProcessManager<I, S, B> processManager, S state, Version version) {
        super(processManager, state, version);
    }
}
