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

package io.spine.client.given;

import io.spine.test.client.tasks.CTask;
import io.spine.test.client.tasks.CTaskId;
import io.spine.test.client.tasks.command.ArchiveCTask;
import io.spine.test.client.tasks.command.CreateCTask;
import io.spine.test.client.tasks.command.DeleteCTask;
import io.spine.test.client.tasks.command.RestoreCTask;
import io.spine.test.client.tasks.command.UnarchiveCTask;
import io.spine.testing.core.given.GivenUserId;

/**
 * Test environment for the routines interacting
 * with {@linkplain io.spine.test.client.ClientTestContext#tasks() Tasks} bounded context.
 */
public final class ClientTasksTestEnv {

    /**
     * Prevents direct instantiation of this test environment.
     */
    private ClientTasksTestEnv() {
    }

    public static CreateCTask createCTask(String name) {
        var cmd = CreateCTask.newBuilder()
                .setId(CTaskId.generate())
                .setName(name)
                .setAuthor(GivenUserId.generated())
                .build();
        return cmd;
    }

    public static DeleteCTask deleteCTask(CTaskId id) {
        var cmd = DeleteCTask.newBuilder()
                .setId(id)
                .build();
        return cmd;
    }

    public static RestoreCTask restoreCTask(CTaskId id) {
        var cmd = RestoreCTask.newBuilder()
                .setId(id)
                .build();
        return cmd;
    }

    public static ArchiveCTask archiveCTask(CTaskId id) {
        var cmd = ArchiveCTask.newBuilder()
                .setId(id)
                .build();
        return cmd;
    }

    public static UnarchiveCTask unarchiveCTask(CTaskId id) {
        var cmd = UnarchiveCTask.newBuilder()
                .setId(id)
                .build();
        return cmd;
    }

    public static CTask stateAfter(CreateCTask createTask) {
        var expectedState = CTask.newBuilder()
                .setId(createTask.getId())
                .setName(createTask.getName())
                .setAuthor(createTask.getAuthor())
                .build();
        return expectedState;
    }
}
