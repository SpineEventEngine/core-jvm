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

package io.spine.server.model.given;

import io.spine.test.reflect.ProjectId;
import io.spine.test.reflect.ReflectRejections.InvalidProjectName;
import io.spine.test.reflect.command.RefCreateProject;
import io.spine.test.reflect.command.RefStartProject;
import io.spine.test.reflect.event.RefProjectCreated;

import static io.spine.base.Identifier.newUuid;

public class Given {

    /** Prevents instantiation of this utility class. */
    private Given() {
    }

    private static ProjectId newProjectId() {
        var uuid = newUuid();
        return ProjectId.newBuilder()
                .setId(uuid)
                .build();
    }

    public static class EventMessage {

        private static final ProjectId DUMMY_PROJECT_ID = newProjectId();
        private static final RefProjectCreated PROJECT_CREATED = projectCreated(DUMMY_PROJECT_ID);

        /** Prevents instantiation of this utility class. */
        private EventMessage() {
        }

        public static RefProjectCreated projectCreated() {
            return PROJECT_CREATED;
        }

        public static RefProjectCreated projectCreated(ProjectId id) {
            return RefProjectCreated.newBuilder()
                    .setProjectId(id)
                    .build();
        }
    }

    public static class CommandMessage {

        /** Prevents instantiation of this utility class. */
        private CommandMessage() {
        }

        public static RefCreateProject createProject() {
            return RefCreateProject.newBuilder()
                    .setProjectId(newProjectId())
                    .build();
        }

        public static RefStartProject startProject() {
            return RefStartProject.newBuilder()
                    .setProjectId(newProjectId())
                    .build();
        }
    }

    public static class RejectionMessage {

        private static final ProjectId DUMMY_PROJECT_ID = newProjectId();
        private static final InvalidProjectName INVALID_PROJECT_NAME =
                invalidProjectName(DUMMY_PROJECT_ID);

        /** Prevents instantiation of this utility class. */
        private RejectionMessage() {
        }

        public static InvalidProjectName invalidProjectName() {
            return INVALID_PROJECT_NAME;
        }

        private static InvalidProjectName invalidProjectName(ProjectId id) {
            var invalidProjectName = InvalidProjectName.newBuilder()
                    .setProjectId(id)
                    .build();
            return invalidProjectName;
        }
    }
}
