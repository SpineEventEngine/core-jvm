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
import io.spine.test.aggregate.rejection.Rejections;

import java.util.Optional;

/**
 * An aggregate class that reacts only on rejections, and neither handles commands, nor
 * reacts on events.
 */
public class RejectionReactingAggregate
        extends Aggregate<ProjectId, ParentState, ParentState.Builder> {

    public static final String PARENT_ARCHIVED = "parent-archived";

    private RejectionReactingAggregate(ProjectId id) {
        super(id);
    }

    @React
    Optional<AggProjectArchived> on(Rejections.AggCannotStartArchivedProject rejection) {
        var childIdList = rejection.getChildProjectIdList();
        if (childIdList.contains(id())) {
            var event = AggProjectArchived.newBuilder()
                    .setProjectId(id())
                    .build();
            builder().setValue(PARENT_ARCHIVED);
            return Optional.of(event);
        } else {
            return Optional.empty();
        }
    }
}
