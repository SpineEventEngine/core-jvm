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
import io.spine.base.CommandMessage;
import io.spine.core.CommandContext;
import io.spine.model.contexts.projects.command.SigAddTaskToProject;
import io.spine.model.contexts.projects.command.SigAssignTask;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigCreateTask;
import io.spine.model.contexts.projects.command.SigPauseTask;
import io.spine.model.contexts.projects.command.SigRemoveTaskFromProject;
import io.spine.model.contexts.projects.command.SigSetProjectOwner;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.command.SigStopTask;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.model.ReceptorRules;
import io.spine.server.tuple.EitherOf2;
import io.spine.server.tuple.Pair;

import java.util.Optional;

import static io.spine.server.command.model.given.commander.TestCommandMessage.startTask;

/**
 * A standalone commander that declares valid {@link Command} substitution methods.
 *
 * <p>This class declares the duplicate handlers for some commands, hence it cannot be
 * registered in any Bounded Context. This is done for simplicity of enumerating all possible
 * combinations of parameters.
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class ValidCommander extends AbstractCommander {

    @Command
    SigStartTask singleMsgSingleResult(SigAssignTask command) {
        return startTask();
    }

    @Command
    @SuppressWarnings("DoNotCallSuggester") // Not relevant in this case of to test data.
    SigSetProjectOwner declaredRejection(SigCreateProject command) throws SigCannotCreateProject {
        throw SigCannotCreateProject.newBuilder().build();
    }

    @Command
    SigStartTask msgWithCtxSingleResult(SigAssignTask command, CommandContext ctx) {
        return startTask();
    }

    @Command
    Pair<SigAssignTask, SigStartTask> singleMsgPairResult(SigAddTaskToProject command) {
        return Pair.of(TestCommandMessage.assignTask(), startTask());
    }

    @Command
    Pair<SigAssignTask, SigStartTask>
    msgWithCtxPairResult(SigAddTaskToProject command, CommandContext ctx) {
        return Pair.of(TestCommandMessage.assignTask(), startTask());
    }

    @Command
    Pair<SigAddTaskToProject, Optional<SigStartTask>>
    pairWithOptionalResult(SigCreateTask command) {
        return Pair.withNullable(TestCommandMessage.addTask(), null);
    }

    @Command
    Pair<SigAddTaskToProject, Optional<SigStartTask>>
    msgWithCtxPairWithOptional(SigCreateTask command, CommandContext ctx) {
        return Pair.withNullable(TestCommandMessage.addTask(), null);
    }

    @Command
    EitherOf2<SigStopTask, SigPauseTask> singleMsgEitherOf2(SigRemoveTaskFromProject cmd) {
        return EitherOf2.withB(TestCommandMessage.pauseTask());
    }

    @Command
    EitherOf2<SigStopTask, SigPauseTask>
    msgWithCtxEitherOf2(SigRemoveTaskFromProject cmd, CommandContext ctx) {
        return EitherOf2.withB(TestCommandMessage.pauseTask());
    }

    @Command
    Iterable<CommandMessage> singleMsgIterableResult(SigAssignTask command) {
        return ImmutableList.of(startTask());
    }

    @Command
    Iterable<CommandMessage> msgWithCtxIterableResult(SigAssignTask command, CommandContext ctx) {
        return ImmutableList.of(startTask());
    }

    @Command
    @SuppressWarnings({
            "MethodMayBeStatic" /* Tests need an instance method. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    private SigStartTask privateHandler(SigAssignTask command) {
        return startTask();
    }

    @Command
    @SuppressWarnings({
            "ProtectedMemberInFinalClass" /* The ID used by IDEA. */,
            "ProtectedMembersInFinalClass" /* The ID used by Error Prone. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    protected SigStartTask protectedHandler(SigAssignTask command) {
        return startTask();
    }

    @Command
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    public SigStartTask publicHandler(SigAssignTask command) {
        return startTask();
    }
}
