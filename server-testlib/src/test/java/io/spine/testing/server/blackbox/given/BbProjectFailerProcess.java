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

package io.spine.testing.server.blackbox.given;

import io.spine.server.command.Assign;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;
import io.spine.testing.server.blackbox.BbProjectFailer;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.command.BbFailProject;
import io.spine.testing.server.blackbox.event.BbProjectFailed;
import io.spine.testing.server.blackbox.probe.FailedHandlerGuard;

/**
 * Test environment for testing
 * {@link FailedHandlerGuard FailedHandlerGuard} integration.
 */
public final class BbProjectFailerProcess
        extends ProcessManager<BbProjectId, BbProjectFailer, BbProjectFailer.Builder> {

    @Assign
    @SuppressWarnings("DoNotCallSuggester") // Does not apply to this test env. case.
    BbProjectFailed on(BbFailProject c) {
        throw new RuntimeException("Command handling failed unexpectedly.");
    }

    @React
    @SuppressWarnings("DoNotCallSuggester") // Does not apply to this test env. case.
    NoReaction on(BbProjectFailed e) {
        throw new RuntimeException("Reaction on the event failed unexpectedly.");
    }
}
