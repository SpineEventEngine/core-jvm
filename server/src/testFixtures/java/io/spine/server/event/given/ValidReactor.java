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

package io.spine.server.event.given;

import com.google.common.collect.ImmutableList;
import io.spine.base.EventMessage;
import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.event.SigTaskPaused;
import io.spine.model.contexts.projects.event.SigTaskRemovedFromProject;
import io.spine.model.contexts.projects.event.SigTaskStarted;
import io.spine.model.contexts.projects.event.SigTaskStopped;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.model.ReceptorRules;
import io.spine.server.tuple.EitherOf3;
import io.spine.server.tuple.Pair;

import java.util.Optional;

/**
 * A standalone event reactor that declares valid {@linkplain React event-reacting handlers}
 * for the purposes of {@link io.spine.server.event.model.EventReactorSignatureTest
 * EventReactorSignatureTest}.
 *
 * <p>This class declares the duplicate handlers for some events, hence it cannot be
 * registered in any Bounded Context. This is done for simplicity of enumerating all possible
 * combinations of parameters.
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class ValidReactor extends AbstractEventReactor {

    @React
    SigTaskStarted singleMsgSingleResult(SigTaskAddedToProject event) {
        return taskStarted();
    }

    @React
    Optional<SigTaskStarted> singleMsgOptionalResult(SigTaskAddedToProject event) {
        return Optional.empty();
    }

    @React
    SigTaskStarted msgWithCtxSingleResult(SigTaskAddedToProject event, EventContext ctx) {
        return taskStarted();
    }

    @React
    SigProjectCreated justRejection(ProjectRejections.SigCannotCreateProject rejection) {
        return projectCreated();
    }

    @React
    SigProjectCreated
    rejectionWithCtx(ProjectRejections.SigCannotCreateProject rejection, CommandContext ctx) {
        return projectCreated();
    }

    @React
    SigProjectCreated rejectionWithCommand(ProjectRejections.SigCannotCreateProject rejection,
                                           SigCreateProject command) {
        return projectCreated();
    }

    @React
    SigProjectCreated rejectionWithCommandAndCtx(ProjectRejections.SigCannotCreateProject r,
                                                 SigCreateProject cmd,
                                                 CommandContext ctx) {
        return projectCreated();
    }

    @React
    Pair<SigTaskAddedToProject, SigTaskStarted>
    singleMsgPairResult(SigTaskAddedToProject event) {
        return Pair.of(taskAddedToProject(),
                       taskStarted());
    }

    @React
    Pair<SigTaskAddedToProject, Optional<SigTaskStarted>>
    pairWithOptionalResult(SigTaskAddedToProject event) {
        return Pair.withNullable(taskAddedToProject(), null);
    }

    @React
    EitherOf3<SigTaskPaused, SigTaskStopped, NoReaction>
    eitherOf3Result(SigTaskRemovedFromProject event) {
        return EitherOf3.withC(noReaction());
    }

    @React
    Iterable<EventMessage> iterableResult(SigTaskAddedToProject event) {
        return ImmutableList.of(taskStarted());
    }

    @React
    @SuppressWarnings({
            "MethodMayBeStatic" /* Tests need an instance method. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    private SigTaskStarted privateHandler(SigTaskAddedToProject event) {
        return taskStarted();
    }

    @React
    @SuppressWarnings({
            "ProtectedMemberInFinalClass" /* The ID used by IDEA. */,
            "ProtectedMembersInFinalClass" /* The ID used by Error Prone. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    protected SigTaskStarted protectedHandler(SigTaskAddedToProject event) {
        return taskStarted();
    }

    @React
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    public SigTaskStarted publicHandler(SigTaskAddedToProject event) {
        return taskStarted();
    }

    private static SigProjectCreated projectCreated() {
        return SigProjectCreated.getDefaultInstance();
    }

    private static SigTaskAddedToProject taskAddedToProject() {
        return SigTaskAddedToProject.getDefaultInstance();
    }

    private static SigTaskStarted taskStarted() {
        return SigTaskStarted.getDefaultInstance();
    }
}
