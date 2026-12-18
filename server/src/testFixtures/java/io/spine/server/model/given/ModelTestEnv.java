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

package io.spine.server.model.given;

import io.spine.server.command.Command;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.procman.ProcessManager;
import io.spine.server.test.shared.EmptyProcess;
import io.spine.test.reflect.command.RefCreateProject;
import io.spine.test.reflect.command.RefStartProject;

/**
 * Test environment for the tests of model classes, such as {@code ModelClassValueSpec}.
 */
public class ModelTestEnv {

    /** Prevents instantiation of this utility class. */
    private ModelTestEnv() {
    }

    /**
     * A commander that declares two methods substituting the same command, which is
     * forbidden by the {@linkplain io.spine.server.command.model.CommanderClass model}.
     */
    @SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
    public static class FaultyCommander
            extends ProcessManager<String, EmptyProcess, EmptyProcess.Builder> {

        private FaultyCommander(String id) {
            super(id);
        }

        @Command
        RefStartProject handle(RefCreateProject cmd) {
            return RefStartProject.getDefaultInstance();
        }

        @Command
        RefStartProject handleAgain(RefCreateProject cmd) {
            return RefStartProject.getDefaultInstance();
        }
    }
}
