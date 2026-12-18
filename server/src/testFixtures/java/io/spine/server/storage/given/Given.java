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

package io.spine.server.storage.given;

import io.spine.test.storage.StgProjectId;
import io.spine.test.storage.command.StgAddTask;
import io.spine.test.storage.command.StgCreateProject;
import io.spine.test.storage.command.StgStartProject;
import io.spine.test.storage.event.StgProjectCreated;

import static io.spine.base.Identifier.newUuid;

public class Given {

    /** Prevent instantiation of this utility class. */
    private Given() {
    }

    public static class EventMessage {

        private EventMessage() {
        }

        public static StgProjectCreated projectCreated(StgProjectId id) {
            return StgProjectCreated.newBuilder()
                    .setProjectId(id)
                    .build();
        }
    }

    public static class CommandMessage {

        private CommandMessage() {
        }

        public static StgCreateProject createProject() {
            return StgCreateProject.newBuilder()
                    .setProjectId(newProjectId())
                    .build();
        }

        public static StgCreateProject createProject(StgProjectId id) {
            return StgCreateProject.newBuilder()
                    .setProjectId(id)
                    .build();
        }

        public static StgAddTask addTask(StgProjectId id) {
            return StgAddTask.newBuilder()
                    .setProjectId(id)
                    .build();
        }

        public static StgStartProject startProject(StgProjectId id) {
            return StgStartProject.newBuilder()
                    .setProjectId(id)
                    .build();
        }

        private static StgProjectId newProjectId() {
            var uuid = newUuid();
            return StgProjectId.newBuilder()
                    .setId(uuid)
                    .build();
        }
    }
}
