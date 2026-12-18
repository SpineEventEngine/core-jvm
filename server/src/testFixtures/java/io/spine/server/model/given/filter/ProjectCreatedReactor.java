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
import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.React;
import io.spine.test.event.ProjectCreated;
import io.spine.test.model.ModProjectCreated;
import io.spine.test.model.ModProjectStarted;

/**
 * A valid rector.
 *
 * <p>Accepts {@code ProjectCreated}. If the team ID is the predefined {@link #INTERNAL_TEAM_ID},
 * uses one handler method, otherwise uses another.
 */
public final class ProjectCreatedReactor extends AbstractEventReactor {

    public static final String INTERNAL_TEAM_ID = "0000-000-000-0001";

    @React
    ModProjectStarted on(ProjectCreated e) {
        return ModProjectStarted.getDefaultInstance();
    }

    @React
    ModProjectStarted onInternal(@Where(field = "id", equals = INTERNAL_TEAM_ID)
                                 ModProjectCreated e) {
        return ModProjectStarted.newBuilder()
                .setId(e.getId())
                .build();
    }
}
