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

import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.server.bus.DispatcherDelegate;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;

/**
 * A common interface for objects that need to dispatch the
 * {@linkplain io.spine.core.Command commands}, but are unable to implement
 * the {@link io.spine.server.commandbus.CommandDispatcher CommandDispatcher}.
 *
 * <p>A typical example of a {@code CommandDispatcherDelegate} usage is a routine, which
 * simultaneously dispatches different types of messages (e.g., {@code Event}s) in addition
 * to {@code Command}s.
 *
 * <p>In this case such a class would have to implement several
 * {@link io.spine.server.bus.MessageDispatcher MessageDispatcher} child interfaces
 * (such as {@link io.spine.server.commandbus.CommandDispatcher CommandDispatcher} or
 * {@link io.spine.server.event.EventDispatcher EventDispatcher}). However, it is impossible
 * to implement the same {@link io.spine.server.bus.MessageDispatcher#messageClasses()
 * messageClasses()} method several times with the different types of {@code MessageClass}es
 * returned.
 *
 * <p>The same interference takes place in an attempt to implement
 * {@link io.spine.server.bus.UnicastDispatcher#dispatch(io.spine.server.type.MessageEnvelope)
 * UnicastDispatcher.dispatch(MessageEnvelope)} method with the different types of
 * {@code MessageEnvelope}s dispatches simultaneously.
 *
 * <p>That's why unlike {@linkplain io.spine.server.bus.MessageDispatcher MessageDispatcher},
 * this interface defines its own contract for declaring the dispatched
 * {@linkplain CommandClass command classes}, which does not interfere with the
 * {@code MessageDispatcher} API.
 *
 * @see DelegatingCommandDispatcher
 */
@Internal
public interface CommandDispatcherDelegate
        extends DispatcherDelegate<CommandClass, CommandEnvelope> {

    /**
     * Obtains the classes of dispatched commands.
     */
    ImmutableSet<CommandClass> commandClasses();

    /**
     * Dispatches the command and returns the outcome of the dispatching.
     */
    DispatchOutcome dispatchCommand(CommandEnvelope envelope);

    /**
     * Tells if this instance dispatches at least one command.
     */
    default boolean dispatchesCommands() {
        return !commandClasses().isEmpty();
    }
}
