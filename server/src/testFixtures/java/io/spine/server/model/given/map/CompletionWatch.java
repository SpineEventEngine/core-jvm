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

package io.spine.server.model.given.map;

import io.spine.core.Subscribe;
import io.spine.model.contexts.projects.command.SigCreateProject;
import io.spine.model.contexts.projects.command.SigStartProject;
import io.spine.model.contexts.projects.rejection.ProjectRejections;
import io.spine.server.event.AbstractSubscriber;

/**
 * A test environment for the rejection subscriptions tests.
 *
 * <p>The subscriber is interested in the rejection thrown upon trying to
 * {@linkplain SigStartProject start} the project, but not in rejections thrown when the project
 * is just being {@linkplain SigCreateProject created}.
 */
public final class CompletionWatch extends AbstractSubscriber {

    @Subscribe
    void on(ProjectRejections.SigProjectAlreadyCompleted rejection, SigStartProject cmd) {
        // do nothing.
    }
}
