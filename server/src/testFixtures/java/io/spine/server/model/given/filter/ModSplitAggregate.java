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
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.model.ReceptorRules;
import io.spine.test.model.ModCreateProject;
import io.spine.test.model.ModProjectCreated;
import io.spine.test.model.filter.ModProject;

/**
 * This aggregate declares a command-handling method that breaks the contract imposed by
 * {@link Assign}, by using {@link Where} filters.
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
public final class ModSplitAggregate extends Aggregate<String, ModProject, ModProject.Builder> {

    private static final String FANCY_ID = "1";
    private static final String INTERNAL_FANCY_ID = "very fancy project";

    @Assign
    ModProjectCreated handleFancy(@Where(field = "id", equals = FANCY_ID)
                                  ModCreateProject cmd) {
        var e = ModProjectCreated
                .newBuilder()
                .setId(INTERNAL_FANCY_ID)
                .build();
        builder().setProjectId(e.getId());
        return e;
    }

    @Assign
    ModProjectCreated handle(ModCreateProject cmd) {
        var e = ModProjectCreated
                .newBuilder()
                .setId(cmd.getId())
                .build();
        builder().setProjectId(e.getId());
        return e;
    }
}
