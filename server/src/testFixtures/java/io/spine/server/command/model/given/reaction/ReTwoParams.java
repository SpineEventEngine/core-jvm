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

package io.spine.server.command.model.given.reaction;

import io.spine.core.EventContext;
import io.spine.server.command.Command;
import io.spine.test.command.CmdAddTask;
import io.spine.test.command.event.CmdProjectCreated;

/**
 * Provides method accepting event message and context.
 */
public class ReTwoParams extends TestCommandReactor {

    @Command
    CmdAddTask commandOn(CmdProjectCreated event, EventContext context) {
        return CmdAddTask.newBuilder()
                         .setProjectId(event.getProjectId())
                         .build();
    }
}
