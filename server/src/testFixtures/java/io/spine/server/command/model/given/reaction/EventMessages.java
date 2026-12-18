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

package io.spine.server.command.model.given.reaction;

import io.spine.model.contexts.projects.command.SigAddTaskToProject;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.event.SigTaskStarted;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;

/**
 * A test environment for {@link io.spine.server.command.model.CommandReactionSignatureTest
 * CommandReactionSignatureTest}.
 */
final class EventMessages {

    /** Prevents instantiation of this test environment utility. */
    private EventMessages() {
    }

    static SigCannotCreateProject cannotCreateProject() {
        return SigCannotCreateProject.newBuilder()
                                     .build();
    }

    static SigTaskStarted taskStarted() {
        return SigTaskStarted.getDefaultInstance();
    }

    static SigCreateProject createProject() {
        return SigCreateProject.getDefaultInstance();
    }

    static SigAddTaskToProject addTaskToProject() {
        return SigAddTaskToProject.getDefaultInstance();
    }

    static SigStartTask startTask() {
        return SigStartTask.getDefaultInstance();
    }
}
