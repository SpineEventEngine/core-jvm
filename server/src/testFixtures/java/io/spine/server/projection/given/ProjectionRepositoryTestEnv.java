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

import io.spine.core.EventContext;
import io.spine.core.EventId;
import io.spine.core.MessageId;
import io.spine.core.Subscribe;
import io.spine.server.given.organizations.OrganizationEstablished;
import io.spine.server.given.organizations.OrganizationId;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.test.projection.Project;
import io.spine.test.projection.ProjectId;
import io.spine.test.projection.ProjectTaskNames;
import io.spine.test.projection.Task;
import io.spine.test.projection.event.PrjProjectArchived;
import io.spine.test.projection.event.PrjProjectCreated;
import io.spine.test.projection.event.PrjProjectDeleted;
import io.spine.test.projection.event.PrjProjectStarted;
import io.spine.test.projection.event.PrjTaskAdded;
import io.spine.testing.core.given.GivenUserId;

import static io.spine.base.Identifier.newUuid;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.testing.TestValues.randomString;

public class ProjectionRepositoryTestEnv {

    /** Prevent instantiation of this utility class. */
    private ProjectionRepositoryTestEnv() {
    }

    /**
     * Creates a new {@code DispatchedMessageId} with a random {@code EventId}.
     */
    public static MessageId dispatchedEventId() {
        var eventId = EventId.newBuilder()
                .setValue(newUuid())
                .build();
        return MessageId.newBuilder()
                .setId(pack(eventId))
                .setTypeName("dispatched.Event")
                .build();
    }

    /**
     * The projection stub with the event subscribing methods that do nothing.
     *
     * <p>Such a projection allows to reproduce a use case, when the event-handling method
     * does not modify the state of an {@code Entity}. For the newly created entities it could lead
     * to an invalid entry created in the storage.
     */
    public static class NoOpTaskNamesProjection
            extends Projection<ProjectId, ProjectTaskNames, ProjectTaskNames.Builder> {

        public NoOpTaskNamesProjection(ProjectId id) {
            super(id);
        }

        @Subscribe
        void on(PrjProjectCreated event) {
            // do nothing.
        }

        @Subscribe
        void on(PrjTaskAdded event) {
            // do nothing
        }
    }

    /** Stub projection repository. */
    public static class TestProjectionRepository extends TestProjection.Repository {

        @Subscribe
        void apply(PrjProjectCreated event, EventContext eventContext) {
            // NOP
        }
    }

    /** Stub projection repository. */
    public static class NoOpTaskNamesRepository
            extends ProjectionRepository<ProjectId, NoOpTaskNamesProjection, ProjectTaskNames> {
        public NoOpTaskNamesRepository() {
            super();
        }
    }

    /** The projection stub used in tests. */

    public static class GivenEventMessage {

        public static final ProjectId ENTITY_ID = ProjectId.newBuilder()
                                                           .setId("p-123")
                                                           .build();

        private GivenEventMessage() {
            // Prevent instantiation of this utility class.
        }

        public static PrjProjectStarted projectStarted() {
            return PrjProjectStarted.newBuilder()
                                    .setProjectId(ENTITY_ID)
                                    .build();
        }

        public static PrjProjectCreated projectCreated() {
            return PrjProjectCreated.newBuilder()
                                    .setName("Projection test " + randomString())
                                    .setProjectId(ENTITY_ID)
                                    .build();
        }

        public static PrjTaskAdded taskAdded() {
            var task = Task.newBuilder()
                    .setTitle("Test task " + randomString())
                    .build();
            return PrjTaskAdded.newBuilder()
                    .setProjectId(ENTITY_ID)
                    .setTask(task)
                    .build();
        }

        public static PrjProjectArchived projectArchived() {
            return PrjProjectArchived.newBuilder()
                    .setProjectId(ENTITY_ID)
                    .build();
        }

        public static PrjProjectDeleted projectDeleted() {
            return PrjProjectDeleted.newBuilder()
                    .setProjectId(ENTITY_ID)
                    .build();
        }

        public static OrganizationEstablished organizationEstablished() {
            var head = GivenUserId.generated();
            return OrganizationEstablished.newBuilder()
                    .setId(OrganizationId.generate())
                    .setHead(head)
                    .setName("Share holders")
                    .build();
        }
    }

    /**
     * A projection, that handles no messages.
     *
     * <p>It should not be able to register repositories for such classes.
     */
    public static class SensoryDeprivedProjection
            extends Projection<ProjectId, Project, Project.Builder> {

        protected SensoryDeprivedProjection(ProjectId id) {
            super(id);
        }
    }

    /**
     * A repository, that cannot be registered in {@code BoundedContext},
     * since no messages are declared to handle by the {@linkplain SensoryDeprivedProjection
     * projection class}.
     */
    public static class SensoryDeprivedProjectionRepository
            extends ProjectionRepository<ProjectId, SensoryDeprivedProjection, Project> {

    }
}
