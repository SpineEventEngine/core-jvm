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

import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.event.SigTaskAddedToProject;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.server.event.AbstractSubscriber;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.model.ReceptorRules;

/**
 * A standalone event subscriber that declares valid {@link Subscribe event-subscribing
 * handlers}.
 *
 * <p>This class declares the duplicate handlers for some events, hence it cannot be
 * registered in any Bounded Context. This is done for simplicity of enumerating all possible
 * combinations of parameters.
 *
 * @see io.spine.server.event.model.EventSubscriberSignatureTest
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class ValidSubscriber extends AbstractSubscriber {

    @Subscribe
    void singleMsgSingleResult(SigTaskAddedToProject event) {
        // do nothing.
    }

    @Subscribe
    void msgWithCtxSingleResult(SigTaskAddedToProject event, EventContext ctx) {
        // do nothing.
    }

    @Subscribe
    void justRejection(ProjectRejections.SigCannotCreateProject rejection) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithCtx(ProjectRejections.SigCannotCreateProject r, CommandContext ctx) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithCommand(ProjectRejections.SigCannotCreateProject rejection,
                              SigCreateProject command) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithCommandAndCtx(ProjectRejections.SigCannotCreateProject rejection,
                                    SigCreateProject cmd,
                                    CommandContext ctx) {
        // do nothing.
    }

    @Subscribe
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    private void privateHandler(SigTaskAddedToProject event) {
        // do nothing.
    }

    @Subscribe
    @SuppressWarnings({
            "ProtectedMemberInFinalClass" /* The ID used by IDEA. */,
            "ProtectedMembersInFinalClass" /* The ID used by Error Prone. */,
            ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    })
    protected void protectedHandler(SigTaskAddedToProject event) {
        // do nothing.
    }

    @Subscribe
    @SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the access modifier.
    public void publicHandler(SigTaskAddedToProject event) {
        // do nothing.
    }
}
