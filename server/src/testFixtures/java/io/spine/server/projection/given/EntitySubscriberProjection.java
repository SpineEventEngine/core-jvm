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

package io.spine.server.projection.given;

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.StateUpdateRouting;
import io.spine.test.projection.Project;
import io.spine.test.projection.ProjectId;
import io.spine.test.projection.ProjectTaskNames;
import io.spine.test.projection.Task;

import static io.spine.server.route.EventRoute.withId;
import static java.util.stream.Collectors.toList;

public final class EntitySubscriberProjection
        extends Projection<ProjectId, ProjectTaskNames, ProjectTaskNames.Builder> {

    public EntitySubscriberProjection(ProjectId id) {
        super(id);
    }

    @Subscribe
    void onUpdate(Project aggregateState) {
        var taskNames = aggregateState.getTaskList().stream()
                .map(Task::getTitle)
                .collect(toList());
        builder().setProjectId(aggregateState.getId())
                 .setProjectName(aggregateState.getName())
                 .clearTaskName()
                 .addAllTaskName(taskNames);
    }

    public static final class Repository
            extends ProjectionRepository<ProjectId, EntitySubscriberProjection, ProjectTaskNames> {

        @Override
        protected void setupStateRouting(StateUpdateRouting<ProjectId> routing) {
            routing.route(Project.class, (state, context) -> withId(state.getId()));
        }
    }
}
