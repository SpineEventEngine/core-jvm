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

import com.google.common.collect.ImmutableList;
import io.spine.base.CommandMessage;
import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.model.contexts.projects.command.SigAddTaskToProject;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigPauseTask;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.command.SigStopTask;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.server.command.DoNothing;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.model.ReceptorRules;
import io.spine.server.tuple.EitherOf3;
import io.spine.server.tuple.Pair;

import java.util.Optional;

/**
 * A standalone commander that declares valid {@link Command} reaction methods.
 *
 * <p>This class declares the duplicate handlers for some events, hence it cannot be
 * registered in any Bounded Context. This is done for simplicity of enumerating all possible
 * combinations of parameters.
 */
@SuppressWarnings({
        "MethodMayBeStatic",
        DuplicateReceptorError.SUPPRESSION_ID /* Tests check its receptors one by one. */
})
public final class ValidCommander extends AbstractCommander {

    @Command
    SigStartTask singleMsgSingleResult(SigTaskAddedToProject event) {
        return EventMessages.startTask();
    }

    @Command
    Optional<SigStartTask> singleMsgOptionalResult(SigTaskAddedToProject event) {
        return Optional.empty();
    }

    @Command
    SigStartTask msgWithCtxSingleResult(SigTaskAddedToProject event, EventContext ctx) {
        return EventMessages.startTask();
    }

    @Command
    SigCreateProject justRejection(ProjectRejections.SigCannotCreateProject rejection) {
        return EventMessages.createProject();
    }

    @Command
    SigCreateProject rejectionWithCtx(ProjectRejections.SigCannotCreateProject rejection,
                                      CommandContext context) {
        return EventMessages.createProject();
    }

    @Command
    Pair<SigAddTaskToProject, SigStartTask> singleMsgPairResult(SigTaskAddedToProject event) {
        return Pair.of(EventMessages.addTaskToProject(), EventMessages.startTask());
    }

    @Command
    Pair<SigAddTaskToProject, Optional<SigStartTask>>
    pairWithOptionalResult(SigTaskAddedToProject event) {
        return Pair.withNullable(EventMessages.addTaskToProject(), null);
    }

    @Command
    EitherOf3<SigPauseTask, SigStopTask, DoNothing>
    eitherOf3Result(SigTaskAddedToProject event) {
        return EitherOf3.withC(doNothing());
    }

    @Command
    Iterable<CommandMessage> iterableResult(SigTaskAddedToProject event) {
        return ImmutableList.of(EventMessages.startTask());
    }

    @Command
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    private SigStartTask privateHandler(SigTaskAddedToProject event) {
        return EventMessages.startTask();
    }

    @Command
    @SuppressWarnings({
            "ProtectedMemberInFinalClass" /* The ID used by IDEA. */,
            "ProtectedMembersInFinalClass" /* The ID used by Error Prone. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    protected SigStartTask protectedHandler(SigTaskAddedToProject event) {
        return EventMessages.startTask();
    }

    @Command
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    public SigStartTask publicHandler(SigTaskAddedToProject event) {
        return EventMessages.startTask();
    }
}
