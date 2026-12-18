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
import io.spine.base.MessageContext;
import io.spine.core.CommandContext;
import io.spine.model.contexts.projects.command.SigAddTaskToProject;
import io.spine.model.contexts.projects.command.SigAssignTask;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigSetProjectOwner;
import io.spine.model.contexts.projects.event.SigProjectStarted;
import io.spine.model.contexts.projects.event.SigTaskAssigned;
import io.spine.model.contexts.projects.event.SigTaskStarted;
import io.spine.server.command.AbstractAssignee;
import io.spine.server.command.Assign;
import io.spine.server.event.NoReaction;
import io.spine.server.command.DoNothing;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.given.SignatureTestCommand;
import io.spine.server.tuple.EitherOf3;

import java.util.Optional;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A standalone assignee that declares invalid {@link Assign command-handling methods}.
 *
 * <p>Being similar to {@link ValidAssignee}, this class also declares duplicate handlers
 * for the same commands. This is the way to avoid myriads of small classes that enumerate
 * all possible combinations or params.
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class InvalidAssignee extends AbstractAssignee {

    @Assign
    SigTaskStarted noParams() {
        return EventMessages.taskStarted();
    }

    @Assign
    SigTaskStarted nonCommandMessageParam(NoReaction command) {
        return EventMessages.taskStarted();
    }

    @Assign
    SigTaskStarted nonMessageParam(int command) {
        return EventMessages.taskStarted();
    }

    @Assign
    Optional<SigTaskStarted> optionalResult(SigAssignTask command) {
        return Optional.empty();
    }

    @Assign
    SigTaskStarted threeParams(SigAssignTask command, CommandContext ctx, SigAssignTask third) {
        return EventMessages.taskStarted();
    }

    @Assign
    SigTaskStarted wrongFirstParam(NoReaction command, MessageContext msg) {
        return EventMessages.taskStarted();
    }

    @Assign
    SigTaskStarted wrongSecondParam(SigAssignTask command, NoReaction message) {
        return EventMessages.taskStarted();
    }

    @Assign
    SigTaskStarted wrongContext(SigAssignTask command, MessageContext msg) {
        return EventMessages.taskStarted();
    }

    @Assign
    void voidMethod(SigAssignTask command) {
        // do nothing.
    }

    @Assign
    DoNothing commandResult(SigAssignTask command) {
        return DoNothing.getDefaultInstance();
    }

    @Assign
    int nonMessageResult(SigAssignTask command) {
        return 42;
    }

    @Assign
    SigProjectStarted justInterface(SignatureTestCommand command) {
        return EventMessages.projectStarted();
    }

    @Assign
    SigTaskStarted interfaceAndContext(SignatureTestCommand command, CommandContext context) {
        return EventMessages.taskStarted();
    }

    @Assign
    EitherOf3<SigTaskAssigned, SigTaskStarted, NoReaction>
    eitherWithNothing(SigAddTaskToProject command) {
        return EitherOf3.withC(NoReaction.getDefaultInstance());
    }

    @Assign
    Iterable<DoNothing> wrongIterable(SigAddTaskToProject command) {
        return ImmutableList.of();
    }

    @Assign
    SigSetProjectOwner wrongThrowable(SigCreateProject command) throws RuntimeException {
        throw newIllegalStateException("Command assignee has declared an illegal exception.");
    }
}
