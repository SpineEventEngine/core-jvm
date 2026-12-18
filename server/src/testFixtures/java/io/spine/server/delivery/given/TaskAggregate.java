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

package io.spine.server.delivery.given;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.delivery.DCreateTask;
import io.spine.test.delivery.DTask;
import io.spine.test.delivery.DTaskCreated;

public class TaskAggregate extends Aggregate<String, DTask, DTask.Builder> {

    @Assign
    DTaskCreated handle(DCreateTask command) {
        var event = DTaskCreated.newBuilder()
                                .setId(command.getId())
                                .build();
        builder().setId(event.getId());
        return event;
    }
}
