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

import com.google.common.base.MoreObjects;
import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.server.bus.DelegatingDispatcher;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;

import static io.spine.type.Classes.sourceName;

/**
 * A dispatcher of commands that delegates the responsibilities to
 * a {@link CommandDispatcherDelegate}.
 *
 * @see CommandDispatcherDelegate
 */
@Internal
public class DelegatingCommandDispatcher
        implements CommandDispatcher,
                   DelegatingDispatcher<CommandClass, CommandEnvelope> {

    /**
     * A target delegate.
     */
    private final CommandDispatcherDelegate delegate;

    private DelegatingCommandDispatcher(CommandDispatcherDelegate delegate) {
        this.delegate = delegate;
    }

    /**
     * Creates a new instance of {@code DelegatingCommandDispatcher}, proxying the calls
     * to the passed {@code delegate}.
     *
     * @param delegate a delegate to pass the dispatching duties to
     */
    public static DelegatingCommandDispatcher of(CommandDispatcherDelegate delegate) {
        return new DelegatingCommandDispatcher(delegate);
    }

    @Override
    public final ImmutableSet<CommandClass> messageClasses() {
        return delegate.commandClasses();
    }

    @Override
    public final DispatchOutcome dispatch(CommandEnvelope envelope) {
        return delegate.dispatchCommand(envelope);
    }

    @Override
    public CommandDispatcherDelegate delegate() {
        return delegate;
    }

    /**
     * Returns the string representation of this dispatcher.
     *
     * <p>Includes an FQN of the {@code delegate} in order to allow distinguishing
     * {@code DelegatingCommandDispatcher} instances with different delegates.
     */
    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                          .add("commandDelegate", sourceName(delegate.getClass()))
                          .toString();
    }
}
