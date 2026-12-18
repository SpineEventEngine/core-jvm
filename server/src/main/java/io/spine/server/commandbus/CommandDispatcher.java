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

package io.spine.server.commandbus;

import io.spine.server.bus.UnicastDispatcher;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;

/**
 * Delivers commands to their handlers.
 *
 * <p>A dispatcher can deliver more than one class of commands.
 */
public interface CommandDispatcher
        extends UnicastDispatcher<CommandClass, CommandEnvelope> {

    /**
     * Verifies if this instance dispatches at least one command.
     */
    default boolean dispatchesCommands() {
        return !messageClasses().isEmpty();
    }
}
