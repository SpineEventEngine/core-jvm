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
import io.spine.base.MessageContext;
import io.spine.core.EventContext;
import io.spine.core.UserId;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.event.SigTaskStarted;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.server.event.NoReaction;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.given.SignatureTestEvent;

import java.io.IOException;

/**
 * A standalone commander that declares invalid {@link Command} reaction methods.
 *
 * <p>Being similar to {@link ValidCommander}, this class also declares duplicate handlers
 * for the same events. Again, this seems to be the simplest way to test invalid signatures
 * by enumerating different invalid options.
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class InvalidCommander extends AbstractCommander {

    @Command
    SigStartTask noParams() {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask nonEventMessageParam(UserId user) {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask nonMessageParam(int event) {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask threeParams(SigTaskAddedToProject event, EventContext ctx, NoReaction third) {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask wrongSecondParam(SigTaskAddedToProject event, NoReaction message) {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask wrongContext(SigTaskAddedToProject event, MessageContext msg) {
        return EventMessages.startTask();
    }

    @Command
    void voidMethod(SigTaskAddedToProject event) {
        // do nothing.
    }

    @Command
    SigTaskStarted eventResult(SigTaskAddedToProject event) {
        return EventMessages.taskStarted();
    }

    @Command
    int nonMessageResult(SigTaskAddedToProject event) {
        return 18;
    }

    @Command
    SigStartTask justInterface(SignatureTestEvent event) {
        return EventMessages.startTask();
    }

    @Command
    SigStartTask interfaceAndContext(SignatureTestEvent event, EventContext context) {
        return EventMessages.startTask();
    }

    @Command
    Iterable<UserId> wrongIterable(SigTaskAddedToProject event) {
        return ImmutableList.of();
    }

    @Command
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    SigStartTask declaredThrowable(SigTaskAddedToProject event) throws IOException {
        throw new IOException("An invalid commander method has thrown an exception");
    }

    @Command
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    SigStartTask declaredRejection(SigTaskAddedToProject e) throws SigCannotCreateProject {
        throw EventMessages.cannotCreateProject();
    }
}
