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

import com.google.common.collect.ImmutableList;
import io.spine.base.EventMessage;
import io.spine.core.CommandContext;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigPauseTask;
import io.spine.model.contexts.projects.command.SigRemoveTaskFromProject;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigProjectStarted;
import io.spine.model.contexts.projects.event.SigTaskPaused;
import io.spine.model.contexts.projects.event.SigTaskStopped;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.command.AbstractAssignee;
import io.spine.server.command.Assign;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.given.SignatureTestEvent;
import io.spine.server.tuple.EitherOf2;
import io.spine.server.tuple.Pair;
import io.spine.test.reflect.command.RefCreateProject;

import java.util.Optional;

/**
 * A standalone assignee that declares valid {@link Assign command-handling methods}.
 *
 * <p>This class declares the duplicate handlers for some commands, hence it cannot be
 * registered in any Bounded Context. This is done for simplicity of enumerating all possible
 * combinations of parameters.
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class ValidAssignee extends AbstractAssignee {

    @Assign
    SigProjectCreated singleMsgSingleResult(SigCreateProject command) {
        return EventMessages.projectCreated();
    }

    @Assign
    @SuppressWarnings("DoNotCallSuggester") // Not relevant in this case of to test data.
    SigProjectCreated declaredRejection(SigCreateProject cmd) throws SigCannotCreateProject {
        throw SigCannotCreateProject
                .newBuilder()
                .build();
    }

    @Assign
    SignatureTestEvent interfaceResult(SigCreateProject command) {
        return EventMessages.projectCreated();
    }

    @Assign
    SigProjectCreated msgWithCtxSingleResult(RefCreateProject command, CommandContext ctx) {
        return EventMessages.projectCreated();
    }

    @Assign
    Pair<SigProjectCreated, SigProjectStarted> singleMsgPairResult(RefCreateProject command) {
        return Pair.of(EventMessages.projectCreated(), EventMessages.projectStarted());
    }

    @Assign
    Pair<SigProjectCreated, SigProjectStarted>
    msgWithCtxPairResult(RefCreateProject command, CommandContext ctx) {
        return Pair.of(EventMessages.projectCreated(), EventMessages.projectStarted());
    }

    @Assign
    Pair<SigProjectCreated, Optional<SigProjectStarted>>
    pairWithOptionalResult(RefCreateProject command) {
        return Pair.withNullable(EventMessages.projectCreated(), null);
    }

    @Assign
    Pair<SigProjectCreated, Optional<SigProjectStarted>>
    msgWithCtxPairWithOptional(RefCreateProject command, CommandContext ctx) {
        return Pair.withNullable(EventMessages.projectCreated(), null);
    }

    @Assign
    EitherOf2<SigTaskStopped, SigTaskPaused> singleMsgEitherOf2(SigRemoveTaskFromProject cmd) {
        return EitherOf2.withB(EventMessages.taskPaused());
    }

    @Assign
    EitherOf2<SigTaskStopped, SigTaskPaused>
    msgWithCtxEitherOf2(SigRemoveTaskFromProject cmd, CommandContext ctx) {
        return EitherOf2.withB(EventMessages.taskPaused());
    }

    @Assign
    Iterable<EventMessage> singleMsgIterableResult(SigStartTask command) {
        return ImmutableList.of(EventMessages.taskStarted());
    }

    @Assign
    Iterable<EventMessage>
    msgWithCtxIterableResult(SigStartTask command, CommandContext ctx) {
        return ImmutableList.of(EventMessages.taskStarted());
    }

    @Assign
    @SuppressWarnings({
            "MethodMayBeStatic" /* Tests need an instance method. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    private SigTaskPaused privateHandler(SigPauseTask command) {
        return EventMessages.taskPaused();
    }

    @Assign
    @SuppressWarnings({
            "ProtectedMemberInFinalClass" /* The ID used by IDEA. */,
            "ProtectedMembersInFinalClass" /* The ID used by Error Prone. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    protected SigTaskPaused protectedHandler(SigPauseTask command) {
        return EventMessages.taskPaused();
    }

    @Assign
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    public SigTaskPaused publicHandler(@SuppressWarnings("unused") SigPauseTask command) {
        return EventMessages.taskPaused();
    }
}
