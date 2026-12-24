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

package io.spine.server.aggregate.given;

import io.spine.base.CommandMessage;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.client.CommandFactory;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.core.TenantId;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.command.AggStartProject;
import io.spine.test.aggregate.event.AggProjectPaused;
import io.spine.test.aggregate.event.AggTaskStarted;
import io.spine.test.aggregate.task.AggTaskId;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.server.TestEventFactory;

import static io.spine.base.Identifier.newUuid;

public final class DoubleDispatchGuardTestEnv {

    private static final TestEventFactory eventFactory =
            TestEventFactory.newInstance(DoubleDispatchGuardTestEnv.class);
    private static final CommandFactory commandFactory =
            new TestActorRequestFactory(DoubleDispatchGuardTestEnv.class).command();

    /** Prevents instantiation of this test environment. */
    private DoubleDispatchGuardTestEnv() {
    }

    public static TenantId newTenantId() {
        return TenantId.newBuilder()
                .setValue(newUuid())
                .build();
    }

    private static AggTaskId newTaskId() {
        return AggTaskId.newBuilder()
                .setId(Identifier.newUuid())
                .build();
    }

    public static AggCreateProject createProject(ProjectId projectId) {
        return AggCreateProject.newBuilder()
                .setProjectId(projectId)
                .build();
    }

    public static AggStartProject startProject(ProjectId projectId) {
        return AggStartProject.newBuilder()
                .setProjectId(projectId)
                .build();
    }

    public static AggTaskStarted taskStarted(ProjectId projectId) {
        return AggTaskStarted.newBuilder()
                .setTaskId(newTaskId())
                .setProjectId(projectId)
                .build();
    }

    public static AggProjectPaused projectPaused(ProjectId projectId) {
        return AggProjectPaused.newBuilder()
                .setProjectId(projectId)
                .build();
    }

    public static Command command(CommandMessage commandMessage) {
        return commandFactory.create(commandMessage);
    }

    public static Event event(EventMessage eventMessage) {
        return eventFactory.createEvent(eventMessage);
    }
}
