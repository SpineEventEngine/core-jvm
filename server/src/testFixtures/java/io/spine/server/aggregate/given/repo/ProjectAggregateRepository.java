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

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Any;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.Identifier;
import io.spine.core.Origin;
import io.spine.server.Identity;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.EntityRecordChange;
import io.spine.server.entity.storage.EntityEventStorage;
import io.spine.server.route.EventRouting;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.event.AggProjectArchived;
import io.spine.test.aggregate.event.AggProjectDeleted;

import static io.spine.protobuf.AnyPacker.pack;

/**
 * The repository of {@linkplain ProjectAggregate aggregates} used in positive scenarios.
 */
public class ProjectAggregateRepository
        extends AggregateRepository<ProjectId, ProjectAggregate, AggProject> {

    @Override
    protected void setupEventRouting(EventRouting<ProjectId> routing) {
        super.setupEventRouting(routing);
        routing.route(AggProjectArchived.class,
                      (msg, ctx) -> ImmutableSet.copyOf(msg.getChildProjectIdList()))
               .route(AggProjectDeleted.class,
                      (msg, ctx) -> ImmutableSet.copyOf(msg.getChildProjectIdList()));

    }

    void storeAggregate(ProjectAggregate aggregate) {
        store(aggregate);
        postStateUpdate(aggregate);
    }

    private void postStateUpdate(ProjectAggregate aggregate) {
        var id = Identifier.pack(aggregate.id());
        var state = pack(aggregate.state());
        var previousRecord = EntityRecord.newBuilder()
                .setEntityId(id)
                .setState(Any.getDefaultInstance())
                .build();
        var newRecord = previousRecord.toBuilder()
                .setEntityId(id)
                .setState(state)
                .build();
        var change = EntityRecordChange.newBuilder()
                .setPreviousValue(previousRecord)
                .setNewValue(newRecord)
                .build();
        var origin = Identity.byString("some-random-origin");
        lifecycleOf(aggregate.id())
                .onStateChanged(change, ImmutableSet.of(origin), Origin.getDefaultInstance());
    }

    /** Enables the double-dispatch guard, exposing the protected opt-in for tests. */
    @VisibleForTesting
    public void enableGuard() {
        useDoubleDispatchGuard();
    }

    /** Tells whether the double-dispatch guard is enabled, exposing the query for tests. */
    @VisibleForTesting
    public boolean guardEnabled() {
        return doubleDispatchGuardEnabled();
    }

    /** Exposes the event-history depth to the tests. */
    @VisibleForTesting
    public int getEventHistoryDepth() {
        return eventHistoryDepth();
    }

    /** Exposes the event-history depth setter to the tests. */
    @VisibleForTesting
    public void doSetEventHistoryDepth(int depth) {
        setEventHistoryDepth(depth);
    }

    /** Exposes the event journal to the tests. */
    @VisibleForTesting
    public EntityEventStorage<ProjectId> journal() {
        return eventStorage();
    }
}
