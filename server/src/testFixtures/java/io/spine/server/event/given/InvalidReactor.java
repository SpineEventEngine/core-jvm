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
import io.spine.base.MessageContext;
import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.core.UserId;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.event.SigProjectCreated;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.event.SigTaskStarted;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.given.SignatureTestEvent;

import java.io.IOException;

/**
 * A standalone reactor that declares invalid {@linkplain React event-reacting handlers} for
 * the purposes of {@link io.spine.server.event.model.EventReactorSignatureTest
 * EventReactorSignatureTest}.
 *
 * <p>Being similar to {@link ValidReactor}, this class also declares duplicate handlers
 * for the same events. This is the way to avoid lots of small classes enumerating
 * all possible combinations or params.
 *
 * @see io.spine.server.event.model.EventReactorSignatureTest
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class InvalidReactor extends AbstractEventReactor {

    @React
    SigTaskStarted noParams() {
        return taskStarted();
    }

    @React
    SigTaskStarted nonEventMessageParam(UserId user) {
        return taskStarted();
    }

    @React
    SigTaskStarted nonMessageParam(int event) {
        return taskStarted();
    }

    @React
    SigTaskStarted wrongThreeParams(SigTaskAddedToProject e, EventContext ctx, NoReaction third) {
        return taskStarted();
    }

    @React
    SigProjectCreated rejectionAndThreeMoreParams(ProjectRejections.SigCannotCreateProject r,
                                                  SigCreateProject cmd,
                                                  CommandContext ctx,
                                                  UserId user) {
        return projectCreated();
    }

    @React
    SigTaskStarted wrongSecondParam(SigTaskAddedToProject event, NoReaction message) {
        return taskStarted();
    }

    @React
    SigTaskStarted wrongContext(SigTaskAddedToProject event, MessageContext msg) {
        return taskStarted();
    }

    @React
    void voidMethod(SigTaskAddedToProject event) {
        // do nothing.
    }

    @React
    SigStartTask commandResult(SigTaskAddedToProject event) {
        return SigStartTask.getDefaultInstance();
    }

    @React
    int nonMessageResult(SigTaskAddedToProject event) {
        return 18;
    }

    @React
    SigTaskStarted justInterface(SignatureTestEvent event) {
        return taskStarted();
    }

    @React
    SigTaskStarted interfaceAndContext(SignatureTestEvent event, EventContext context) {
        return taskStarted();
    }

    @React
    Iterable<UserId> wrongIterable(SigTaskAddedToProject event) {
        return ImmutableList.of();
    }

    @React
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    SigTaskStarted declaredThrowable(SigTaskAddedToProject event) throws IOException {
        throw new IOException("An invalid reactor method has thrown an exception");
    }

    @React
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    SigTaskStarted declaredRejection(SigTaskAddedToProject e) throws SigCannotCreateProject {
        throw SigCannotCreateProject.newBuilder()
                                    .build();
    }

    private static SigTaskStarted taskStarted() {
        return SigTaskStarted.getDefaultInstance();
    }

    private static SigProjectCreated projectCreated() {
        return SigProjectCreated.getDefaultInstance();
    }
}
