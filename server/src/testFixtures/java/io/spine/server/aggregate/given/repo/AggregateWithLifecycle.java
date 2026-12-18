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

import io.spine.client.ArchivedColumn;
import io.spine.client.DeletedColumn;
import io.spine.client.EntityLifecycleColumn;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.test.shared.LongIdAggregate;
import io.spine.test.aggregate.cli.Evaluate;
import io.spine.test.aggregate.cli.Evaluated;

/**
 * The aggregate that can handle status flags.
 */
public class AggregateWithLifecycle
        extends Aggregate<Long, LongIdAggregate, LongIdAggregate.Builder> {

    @Assign
    Evaluated handle(Evaluate commandMessage) {
        var command = commandMessage.getCmd();
        var result = command + 'd';
        var event = Evaluated
                .newBuilder()
                .setCmd(result)
                .build();
        var msg = RepoOfAggregateWithLifecycle.getMessage(event);
        if (namedAfterColumn(msg, ArchivedColumn.instance())) {
            setArchived(true);
        }
        if (namedAfterColumn(msg, DeletedColumn.instance())) {
            setDeleted(true);
        }
        builder().setValue(event.hashCode());
        return event;
    }

    private static boolean namedAfterColumn(String msg, EntityLifecycleColumn<?> column) {
        return msg.equalsIgnoreCase(column.toString());
    }
}
