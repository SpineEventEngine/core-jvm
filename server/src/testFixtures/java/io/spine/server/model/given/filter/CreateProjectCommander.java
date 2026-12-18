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

package io.spine.server.model.given.filter;

import io.spine.core.Where;
import io.spine.server.command.AbstractCommander;
import io.spine.server.command.Command;
import io.spine.server.model.ReceptorRules;
import io.spine.test.model.ModCreateProject;
import io.spine.test.model.ModStartProject;

/**
 * An invalid commander. Methods receiving commands cannot have {@link Where} filters.
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
public final class CreateProjectCommander extends AbstractCommander {

    @Command
    ModStartProject onCommand(@Where(field = "id", equals = "007")
                              ModCreateProject c) {
        return ModStartProject.newBuilder()
                .setId(c.getId())
                .build();
    }
}
