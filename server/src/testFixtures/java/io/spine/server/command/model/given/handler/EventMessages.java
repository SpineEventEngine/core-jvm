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

package io.spine.server.command.model.given.handler;

import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigProjectStarted;
import io.spine.model.contexts.projects.event.SigTaskPaused;
import io.spine.model.contexts.projects.event.SigTaskStarted;

/**
 * A test environment for {@link io.spine.server.command.CommandHandlerSignatureTest
 * CommandHandlerSignatureTest}.
 */
final class EventMessages {

    /** Prevents this test environment from direct initialization. */
    private EventMessages() {
    }

    static SigTaskStarted taskStarted() {
        return SigTaskStarted.getDefaultInstance();
    }

    static SigTaskPaused taskPaused() {
        return SigTaskPaused.getDefaultInstance();
    }

    static SigProjectStarted projectStarted() {
        return SigProjectStarted.getDefaultInstance();
    }

    static SigProjectCreated projectCreated() {
        return SigProjectCreated.getDefaultInstance();
    }
}
