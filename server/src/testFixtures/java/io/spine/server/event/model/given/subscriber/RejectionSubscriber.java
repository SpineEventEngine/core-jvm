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
import io.spine.core.Subscribe;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject;
import io.spine.server.event.AbstractSubscriber;
import io.spine.server.model.DuplicateReceptorError;

/**
 * A subscriber that has Rejection events subscriptions.
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check its receptors one by one.
public final class RejectionSubscriber extends AbstractSubscriber {

    @Subscribe
    void rejectionWithCommand(SigCannotCreateProject rejection,
                              SigCreateProject command) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithCommandAndCtx(SigCannotCreateProject rejection,
                                    SigCreateProject cmd,
                                    CommandContext ctx) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithoutCommand(SigCannotCreateProject rejection) {
        // do nothing.
    }

    @Subscribe
    void rejectionWithCtx(SigCannotCreateProject rejection,
                          CommandContext ctx) {
        // do nothing.
    }
}
