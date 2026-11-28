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

package io.spine.server.command.model.given.commander;

import com.google.common.collect.ImmutableList;
import io.spine.model.contexts.projects.command.SigAddTaskToProject;
import io.spine.model.contexts.projects.command.SigAssignTask;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigCreateTask;
import io.spine.model.contexts.projects.command.SigPauseTask;
import io.spine.model.contexts.projects.command.SigRemoveTaskFromProject;
import io.spine.model.contexts.projects.command.SigSetProjectOwner;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.command.SigStopTask;
import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigProjectStopped;
import io.spine.model.contexts.projects.event.SigTaskDeleted;
import io.spine.model.contexts.projects.event.SigTaskMoved;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.server.tuple.EitherOf2;
import io.spine.server.tuple.Pair;

import java.util.List;
import java.util.Optional;

import static io.spine.server.command.model.given.commander.TestCommandMessage.addTask;
import static io.spine.server.command.model.given.commander.TestCommandMessage.pauseTask;
import static io.spine.server.command.model.given.commander.TestCommandMessage.startTask;

/**
 * A standalone commander that declares valid {@link Command} substitution methods.
 */
public final class SampleCommander extends AbstractCommander {

    @Command
    Pair<SigAddTaskToProject, Optional<SigStartTask>>
    pairWithOptionalResult(SigCreateTask command) {
        return Pair.withNullable(addTask(), null);
    }

    @Command
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    SigSetProjectOwner declaredRejection(SigCreateProject command) throws SigCannotCreateProject {
        throw SigCannotCreateProject.newBuilder()
                                    .build();
    }

    @Command
    SigPauseTask transform(SigRemoveTaskFromProject cmd) {
        return pauseTask();
    }

    @Command
    List<SigStartTask> toList(SigAssignTask command) {
        return ImmutableList.of(startTask());
    }

    @Command
    SigSetProjectOwner byEvent(SigProjectCreated event) {
        return SigSetProjectOwner.newBuilder().build();
    }

    @Command
    EitherOf2<SigStopTask, SigAssignTask> byEvent(SigProjectStopped event) {
        return EitherOf2.withA(SigStopTask.getDefaultInstance());
    }

    @Command
    SigRemoveTaskFromProject byExternalEvent(SigTaskDeleted event) {
        return SigRemoveTaskFromProject.newBuilder().build();
    }

    @Command
    SigRemoveTaskFromProject byExternalEvent(SigTaskMoved event) {
        return SigRemoveTaskFromProject.newBuilder().build();
    }
}
