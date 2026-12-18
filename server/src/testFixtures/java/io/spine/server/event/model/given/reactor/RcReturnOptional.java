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
import io.spine.test.reflect.event.RefProjectCreated;
import io.spine.test.reflect.event.RefProjectStarted;

import java.util.Optional;

/**
 * Provides reactor method that returns {@link Optional} with an event,
 * if the incoming event has valid identifier. Otherwise, return {@code Optional.empty()}.
 */
public class RcReturnOptional extends TestEventReactor {

    @React
    Optional<RefProjectStarted> react(RefProjectCreated event) {
        if (!event.hasProjectId() || event.getProjectId().getId().contains("xxx")) {
            return Optional.empty();
        }
        return Optional.of(
                RefProjectStarted.newBuilder()
                        .setProjectId(event.getProjectId())
                        .build()
        );
    }
}
