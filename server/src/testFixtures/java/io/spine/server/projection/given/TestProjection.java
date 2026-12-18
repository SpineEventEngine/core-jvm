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

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Multimap;
import com.google.protobuf.Message;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.test.projection.Project;
import io.spine.test.projection.ProjectId;
import io.spine.test.projection.event.PrjProjectArchived;
import io.spine.test.projection.event.PrjProjectCreated;
import io.spine.test.projection.event.PrjProjectDeleted;
import io.spine.test.projection.event.PrjProjectStarted;
import io.spine.test.projection.event.PrjTaskAdded;

import java.util.Set;

/** The projection stub used in tests. */
public class TestProjection
        extends Projection<ProjectId, Project, Project.Builder> {

    /** The event message history we store for inspecting in delivery tests. */
    private static final Multimap<ProjectId, Message> eventMessagesDelivered =
            HashMultimap.create();

    public TestProjection(ProjectId id) {
        super(id);
    }

    public static boolean processed(Message eventMessage) {
        var result = eventMessagesDelivered.containsValue(eventMessage);
        return result;
    }

    /**
     * Returns the IDs of projection instances, which processed the given message.
     *
     * <p>Empty set is returned if no instance processed the given message.
     */
    public static Set<ProjectId> whoProcessed(Message eventMessage) {
        ImmutableSet.Builder<ProjectId> builder = ImmutableSet.builder();
        for (var projectId : eventMessagesDelivered.keySet()) {
            if (eventMessagesDelivered.get(projectId).contains(eventMessage)) {
                builder.add(projectId);
            }
        }
        return builder.build();
    }

    public static void clearMessageDeliveryHistory() {
        eventMessagesDelivered.clear();
    }

    private void keep(Message eventMessage) {
        eventMessagesDelivered.put(id(), eventMessage);
    }

    @Subscribe
    void on(PrjProjectCreated event) {
        // Keep the event message for further inspection in tests.
        keep(event);

        var newState = state().toBuilder()
                .setId(event.getProjectId())
                .setStatus(Project.Status.CREATED)
                .setName(event.getName())
                .build();
        builder().mergeFrom(newState);
    }

    @Subscribe
    void on(PrjTaskAdded event) {
        keep(event);
        builder().addTask(event.getTask());
    }

    /**
     * Handles the {@link io.spine.test.projection.event.PrjProjectStarted} event.
     *
     * @param event
     *         the event message
     * @param ignored
     *         this parameter is left to show that a projection subscriber
     *         can have two parameters
     */
    @Subscribe
    void on(PrjProjectStarted event, @SuppressWarnings("UnusedParameters") EventContext ignored) {
        keep(event);
        var newState = state().toBuilder()
                .setStatus(Project.Status.STARTED)
                .build();
        builder().mergeFrom(newState);
    }

    @Subscribe
    void on(PrjProjectArchived event) {
        keep(event);
        setArchived(true);
    }

    @Subscribe
    void on(PrjProjectDeleted event) {
        keep(event);
        setDeleted(true);
    }

    @Override
    protected void onBeforeCommit() {
        builder().setIdString(id().toString());
    }

    /**
     * Returns the identifier of this projection, as {@code String}.
     */
    public String getIdString() {
       return id().toString();
    }

    public static class Repository
            extends ProjectionRepository<ProjectId, TestProjection, Project> {
    }
}
