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

import com.google.common.collect.ImmutableList;
import io.spine.base.EventMessage;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.client.tasks.CTask;
import io.spine.test.client.tasks.CTaskId;
import io.spine.test.client.tasks.command.ArchiveCTask;
import io.spine.test.client.tasks.command.CreateCTask;
import io.spine.test.client.tasks.command.DeleteCTask;
import io.spine.test.client.tasks.command.RestoreCTask;
import io.spine.test.client.tasks.command.UnarchiveCTask;
import io.spine.test.client.tasks.event.CTaskArchived;
import io.spine.test.client.tasks.event.CTaskCreated;
import io.spine.test.client.tasks.event.CTaskDeleted;
import io.spine.test.client.tasks.event.CTaskRestored;
import io.spine.test.client.tasks.event.CTaskUnarchived;

import java.util.List;

public final class TaskAggregate extends Aggregate<CTaskId, CTask, CTask.Builder> {

    /**
     * Handles a {@code CreateTask} command and emits a {@code TaskCreated} event.
     *
     * <p>The event is not declared in the signature on purpose. As for now, there is no reliable
     * way to tell which Bounded Context the {@code TaskCreated} event belongs to.
     */
    @Assign
    List<EventMessage> handle(CreateCTask cmd) {
        var event = CTaskCreated.newBuilder()
                .setId(cmd.getId())
                .setName(cmd.getName())
                .setAuthor(cmd.getAuthor())
                .build();
        builder().setName(event.getName())
                 .setAuthor(event.getAuthor());
        return ImmutableList.of(event);
    }

    @Assign
    CTaskDeleted handle(DeleteCTask cmd) {
        var event = CTaskDeleted.newBuilder()
                .setId(cmd.getId())
                .build();
        setDeleted(true);
        return event;
    }

    @Assign
    CTaskRestored handle(RestoreCTask cmd) {
        var event = CTaskRestored.newBuilder()
                .setId(cmd.getId())
                .build();
        setDeleted(false);
        return event;
    }

    @Assign
    CTaskArchived handle(ArchiveCTask cmd) {
        var event = CTaskArchived.newBuilder()
                .setId(cmd.getId())
                .build();
        setArchived(true);
        return event;
    }

    @Assign
    CTaskUnarchived handle(UnarchiveCTask cmd) {
        var event = CTaskUnarchived.newBuilder()
                .setId(cmd.getId())
                .build();
        setArchived(false);
        return event;
    }
}
