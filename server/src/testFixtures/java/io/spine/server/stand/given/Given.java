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

package io.spine.server.stand.given;

import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.client.ResponseFormat;
import io.spine.client.TargetFilters;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.entity.EntityRecord;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRoute;
import io.spine.server.route.EventRouting;
import io.spine.test.projection.Project;
import io.spine.test.projection.ProjectId;
import io.spine.test.projection.event.PrjProjectCreated;
import org.jspecify.annotations.Nullable;

import java.util.Iterator;
import java.util.Optional;

import static io.spine.base.Identifier.newUuid;

public class Given {

    private static final String PROJECT_UUID = newUuid();

    private Given() {
    }

    /**
     * An implementation of a projection repository, which allows to
     * {@linkplain StandTestProjectionRepository#setRecords(Iterator) pre-set} the records to return
     * in {@code find...()} and {@code load...()} calls.
     *
     * <p>If the records were not pre-set, the repository behaves as usual.
     */
    public static class StandTestProjectionRepository
            extends ProjectionRepository<ProjectId, StandTestProjection, Project> {

        private @Nullable Iterator<EntityRecord> records;

        private static final EventRoute<ProjectId, PrjProjectCreated> EVENT_TARGETS_FN =
                (msg, ctx) -> ImmutableSet.of(ProjectId.newBuilder()
                                                      .setId(PROJECT_UUID)
                                                      .build());

        public void setRecords(Iterator<EntityRecord> records) {
            this.records = records;
        }

        @Internal
        @Override
        public Iterator<EntityRecord> findRecords(ResponseFormat format) {
            return records == null ? super.findRecords(format) : records;
        }

        @Internal
        @Override
        public Iterator<EntityRecord> findRecords(TargetFilters filters, ResponseFormat format) {
            return records == null ? super.findRecords(filters, format) : records;
        }

        @Override
        public Optional<StandTestProjection> find(ProjectId id) {
            return Optional.of(new StandTestProjection(id));
        }

        @Override
        protected void setupEventRouting(EventRouting<ProjectId> routing) {
            super.setupEventRouting(routing);
            routing.route(PrjProjectCreated.class, EVENT_TARGETS_FN);
        }
    }

    public static final class StandTestProjection
            extends Projection<ProjectId, Project, Project.Builder> {

        public StandTestProjection(ProjectId id) {
            super(id);
        }

        @SuppressWarnings("unused") // OK for test class.
        @Subscribe
        void handle(PrjProjectCreated event, EventContext context) {
            builder().setId(event.getProjectId());
        }
    }
}
