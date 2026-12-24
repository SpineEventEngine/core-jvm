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

package io.spine.server.commandbus.given;

import com.google.common.collect.ImmutableSet;
import io.spine.server.commandbus.CommandDispatcher;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.MessageEnvelope;
import io.spine.test.commandbus.command.CmdBusAddTask;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;

public class MultiTenantCommandBusTestEnv {

    /** Prevents instantiation of this utility class. */
    private MultiTenantCommandBusTestEnv() {
    }

    /**
     * The dispatcher that remembers that
     * {@link CommandDispatcher#dispatch(MessageEnvelope) dispatch()}
     * was called.
     */
    public static class AddTaskDispatcher implements CommandDispatcher {

        private boolean dispatcherInvoked = false;

        @Override
        public ImmutableSet<CommandClass> messageClasses() {
            return CommandClass.setOf(CmdBusAddTask.class);
        }

        @Override
        public DispatchOutcome dispatch(CommandEnvelope envelope) {
            dispatcherInvoked = true;
            return successfulOutcome(envelope);
        }

        public boolean wasDispatcherInvoked() {
            return dispatcherInvoked;
        }
    }
}
