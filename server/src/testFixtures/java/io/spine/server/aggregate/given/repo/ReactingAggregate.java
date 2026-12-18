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

package io.spine.server.aggregate.given.repo;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.event.React;
import io.spine.test.aggregate.ParentState;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.event.AggProjectArchived;
import io.spine.test.aggregate.event.AggProjectDeleted;

import java.util.Optional;

/**
 * An aggregate class that reacts only on events and does not handle commands.
 */
public class ReactingAggregate
        extends Aggregate<ProjectId, ParentState, ParentState.Builder> {

    public static final String PROJECT_ARCHIVED = "PROJECT_ARCHIVED";
    public static final String PROJECT_DELETED = "PROJECT_DELETED";

    private ReactingAggregate(ProjectId id) {
        super(id);
    }

    /**
     * Emits {@link io.spine.test.aggregate.event.AggProjectArchived} if the event is from
     * the parent project.
     *
     * <p>Otherwise returns empty iterable.
     */
    @React
    Optional<AggProjectArchived> on(AggProjectArchived event) {
        if (event.getChildProjectIdList()
                 .contains(id())) {
            var reaction = AggProjectArchived.newBuilder()
                    .setProjectId(id())
                    .build();
            builder().setValue(PROJECT_ARCHIVED);
            return Optional.of(reaction);
        } else {
            return Optional.empty();
        }
    }

    /**
     * Emits {@link io.spine.test.aggregate.event.AggProjectDeleted} if the event is from
     * the parent project.
     *
     * <p>Otherwise returns empty iterable.
     */
    @React
    Optional<AggProjectDeleted> on(AggProjectDeleted event) {
        if (event.getChildProjectIdList()
                 .contains(id())) {
            var reaction = AggProjectDeleted.newBuilder()
                    .setProjectId(id())
                    .build();
            builder().setValue(PROJECT_DELETED);
            return Optional.of(reaction);
        } else {
            return Optional.empty();
        }
    }
}
