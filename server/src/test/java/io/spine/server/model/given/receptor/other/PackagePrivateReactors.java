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
 * Process managers with a package-private {@code @React} method, for the subclasses
 * declared in another package.
 *
 * <p>The classes are in Java, since Kotlin has no package-private methods.
 */
public final class PackagePrivateReactors {

    /**
     * Prevents the utility class instantiation.
     */
    private PackagePrivateReactors() {
    }

    /**
     * A process manager which declares a package-private {@code @React} method.
     *
     * <p>The class is not abstract, since an abstract class cannot declare receptors.
     * A class of another package cannot override the method, so it is never called
     * for such a class.
     */
    public static class ReactingBase
            extends ProcessManager<ProjectId, Project, Project.Builder> {

        protected ReactingBase(ProjectId id) {
            super(id);
        }

        @React
        NoReaction on(PmProjectStarted event) {
            return NoReaction.getDefaultInstance();
        }
    }

    /**
     * A process manager which overrides the package-private {@code @React}
     * method of its superclass with a {@code public} one.
     *
     * <p>A class of another package can override the {@code public} method, and so,
     * the package-private one.
     *
     * <p>The class does not annotate the override, so the runtime would reject the class itself.
     */
    @SuppressWarnings(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Used only as a superclass.
    public static class WideningBase extends ReactingBase {

        protected WideningBase(ProjectId id) {
            super(id);
        }

        @Override
        public NoReaction on(PmProjectStarted event) {
            return NoReaction.getDefaultInstance();
        }
    }
}
