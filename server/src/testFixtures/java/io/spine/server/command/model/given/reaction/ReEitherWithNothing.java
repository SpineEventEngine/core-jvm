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

import io.spine.server.command.Command;
import io.spine.server.command.DoNothing;
import io.spine.server.tuple.EitherOf3;
import io.spine.test.command.CmdAddTask;
import io.spine.test.command.CmdStartTask;
import io.spine.test.command.event.CmdProjectCreated;

/**
 * Optionally generates a command.
 *
 * <p>To make it generate a command pass the event {@link CmdProjectCreated} with
 * {@link CmdProjectCreated#getInitialize() initialize} attribute set to {@code true}.
 */
public class ReEitherWithNothing extends TestCommandReactor {

    @Command
    EitherOf3<CmdAddTask, CmdStartTask, DoNothing> commandOn(CmdProjectCreated event) {
        if (event.getInitialize()) {
            return EitherOf3.withA(CmdAddTask.newBuilder()
                                         .setProjectId(event.getProjectId())
                                         .build());
        }
        return EitherOf3.withC(DoNothing.getDefaultInstance());
    }
}
