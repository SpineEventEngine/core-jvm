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

package io.spine.server.event.model.given.subscriber;

import io.spine.base.MessageContext;
import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.core.UserId;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigStartTask;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.model.contexts.projects.rejection.SigCannotCreateProject;
import io.spine.server.event.AbstractSubscriber;
import io.spine.server.event.NoReaction;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.given.SignatureTestEvent;

import java.io.IOException;

/**
 * A standalone event subscriber that declares invalid {@link Subscribe event-subscribing
 * handlers}.
 *
 * <p>Being similar to {@link ValidSubscriber}, this class also declares duplicate handlers
 * for the same events. This is the way to avoid lots of small classes enumerating
 * all possible combinations or params.
 *
 * @see io.spine.server.event.model.EventSubscriberSignatureTest
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class InvalidSubscriber extends AbstractSubscriber {

    @Subscribe
    void noParams() {
        // do nothing.
    }

    @Subscribe
    void nonEventMessageParam(UserId user) {
        // do nothing.
    }

    @Subscribe
    void nonMessageParam(int event) {
        // do nothing.
    }

    @Subscribe
    void wrongThreeParams(SigTaskAddedToProject event, EventContext ctx, NoReaction third) {
        // do nothing.
    }

    @Subscribe
    void rejectionAndThreeMoreParams(ProjectRejections.SigCannotCreateProject rejection,
                                     SigCreateProject cmd,
                                     CommandContext ctx,
                                     UserId user) {
        // do nothing.
    }

    @Subscribe
    void wrongSecondParam(SigTaskAddedToProject event, NoReaction message) {
        // do nothing.
    }

    @Subscribe
    void wrongContext(SigTaskAddedToProject event, MessageContext msg) {
        // do nothing.
    }

    @Subscribe
    SigStartTask messageResult(SigTaskAddedToProject event) {
        return SigStartTask.getDefaultInstance();
    }

    @Subscribe
    int nonMessageResult(SigTaskAddedToProject event) {
        return 18;
    }

    @Subscribe
    void justInterface(SignatureTestEvent event) {
        // do nothing.
    }

    @Subscribe
    void interfaceAndContext(SignatureTestEvent event, EventContext context) {
        // do nothing.
    }

    @Subscribe
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    void declaredThrowable(SigTaskAddedToProject event) throws IOException {
        throw new IOException("An invalid subscriber method has thrown an exception");
    }

    @Subscribe
    @SuppressWarnings("DoNotCallSuggester") // Always throws for the purpose of the tests.
    void declaredRejection(SigTaskAddedToProject e) throws SigCannotCreateProject {
        throw SigCannotCreateProject.newBuilder()
                                    .build();
    }
}
