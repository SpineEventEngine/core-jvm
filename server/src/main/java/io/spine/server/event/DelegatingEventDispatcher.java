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

package io.spine.server.event;

import com.google.common.base.MoreObjects;
import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.server.bus.DelegatingDispatcher;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.model.Classes.sourceName;

/**
 * An {@link EventDispatcher} that delegates the responsibilities to an aggregated {@link
 * EventDispatcherDelegate delegate instance}.
 *
 * @see EventDispatcherDelegate
 */
@Internal
public final class DelegatingEventDispatcher
        implements EventDispatcher,
                   DelegatingDispatcher<EventClass, EventEnvelope> {

    /**
     * A target delegate.
     */
    private final EventDispatcherDelegate delegate;

    /**
     * Creates a new instance of {@code DelegatingCommandDispatcher}, proxying the calls
     * to the passed {@code delegate}.
     *
     * @param delegate a delegate to pass the dispatching duties to
     * @return new instance
     */
    public static DelegatingEventDispatcher of(EventDispatcherDelegate delegate) {
        checkNotNull(delegate);
        return new DelegatingEventDispatcher(delegate);
    }

    private DelegatingEventDispatcher(EventDispatcherDelegate delegate) {
        this.delegate = delegate;
    }

    @Override
    public ImmutableSet<EventClass> messageClasses() {
        return delegate.events();
    }

    @Override
    public DispatchOutcome dispatch(EventEnvelope event) {
        return delegate.dispatchEvent(event);
    }

    @Override
    public boolean canDispatch(EventEnvelope envelope) {
        return delegate.canDispatchEvent(envelope);
    }

    @Override
    public EventDispatcherDelegate delegate() {
        return delegate;
    }

    /**
     * Returns the string representation of this dispatcher.
     *
     * <p>Includes an FQN of the {@code delegate} in order to allow distinguishing
     * {@code DelegatingEventDispatcher} instances with different delegates.
     */
    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                          .add("eventDelegate", sourceName(delegate.getClass()))
                          .toString();
    }
}
