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
import io.spine.server.command.Assign;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.SubProjectList;
import io.spine.test.aggregate.command.AggCreateProjectWithChildren;
import io.spine.test.aggregate.command.AggStartProjectWithChildren;
import io.spine.test.aggregate.event.AggProjectCreated;
import io.spine.test.aggregate.event.AggProjectStarted;
import io.spine.test.aggregate.rejection.AggCannotStartArchivedProject;

/**
 * The aggregate keeping the list of child project IDs,
 * which we use in rejecting subsequent commands.
 */
final class RejectingAggregate
        extends Aggregate<ProjectId, SubProjectList, SubProjectList.Builder> {

    private RejectingAggregate(ProjectId id) {
        super(id);
    }

    @Assign
    AggProjectCreated on(AggCreateProjectWithChildren cmd) {
        var event = AggProjectCreated.newBuilder()
                .setProjectId(cmd.getProjectId())
                .addAllChildProjectId(cmd.getChildProjectIdList())
                .build();
        builder().addAllItem(event.getChildProjectIdList());
        return event;
    }

    @Assign
    @SuppressWarnings("DoNotCallSuggester") // OK to always throw in this test env. method.
    AggProjectStarted on(AggStartProjectWithChildren cmd) throws AggCannotStartArchivedProject {
        throw AggCannotStartArchivedProject.newBuilder()
                .setProjectId(id())
                .addAllChildProjectId(state().getItemList())
                .build();
    }
}
