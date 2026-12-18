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

package io.spine.server.event.model.given.reactor;

import io.spine.server.event.React;
import io.spine.server.tuple.Pair;
import io.spine.test.reflect.event.RefProjectAssigned;
import io.spine.test.reflect.event.RefProjectCreated;
import io.spine.test.reflect.event.RefProjectStarted;

import java.util.Optional;

public class RcReturnPair extends TestEventReactor {

    @React
    Pair<RefProjectStarted, Optional<RefProjectAssigned>> react(RefProjectCreated event) {
        var refProjectStarted = RefProjectStarted.newBuilder()
                .setProjectId(event.getProjectId())
                .build();
        var refProjectAssigned =
                event.hasAssignee()
                ? RefProjectAssigned.newBuilder()
                        .setProjectId(event.getProjectId())
                        .setAssignee(event.getAssignee())
                        .build()
                : null;

        return Pair.withNullable(refProjectStarted, refProjectAssigned);
    }
}
