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

package io.spine.server.model.given.receptor.other;

import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.model.MisplacedReceptorAnnotationError;
import io.spine.server.procman.ProcessManager;
import io.spine.test.procman.Project;
import io.spine.test.procman.ProjectId;
import io.spine.test.procman.event.PmProjectStarted;

/**
 * A process manager which declares a {@code static} {@code @React} method.
 *
 * <p>The class is in Java, since Kotlin has no {@code static} methods other than
 * the copies of the {@code @JvmStatic} functions of companion objects.
 */
// Rejected at runtime.
@SuppressWarnings({MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor"})
public final class StaticReactingJavaProcess
        extends ProcessManager<ProjectId, Project, Project.Builder> {

    public StaticReactingJavaProcess(ProjectId id) {
        super(id);
    }

    @React
    static NoReaction on(PmProjectStarted event) {
        return NoReaction.getDefaultInstance();
    }
}
