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

import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.server.bus.DispatcherDelegate;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

/**
 * A common interface for objects that need to dispatch {@linkplain io.spine.core.Event events},
 * but are unable to implement {@link io.spine.server.event.EventDispatcher EventDispatcher}.
 *
 * <p>This interface defines its own contract for dispatching events, instead of extending
 * the {@link io.spine.server.bus.MessageDispatcher MessageDispatcher} interface.
 * Such an arrangement allows classes that dispatch messages other than events
 * (by implementing {@link io.spine.server.bus.MessageDispatcher MessageDispatcher}), to also
 * dispatch events by implementing <em>this</em> interface.
 *
 * @see DelegatingEventDispatcher
 */
@Internal
public interface EventDispatcherDelegate extends DispatcherDelegate<EventClass, EventEnvelope> {

    /**
     * Obtains all event classes dispatched by this delegate.
     */
    ImmutableSet<EventClass> events();

    /**
     * Dispatches the event and returns the outcome of dispatching.
     */
    DispatchOutcome dispatchEvent(EventEnvelope event);

    /**
     * Returns immutable set with one element with the identity of the multicast dispatcher
     * that dispatches messages to itself.
     *
     * @implNote The identity is obtained as the result of {@link Object#toString()
     * EventDispatcherDelegate.toString()}.
     *
     * @return immutable set with the dispatcher delegate identity
     */
    default ImmutableSet<String> identity() {
        return ImmutableSet.of(this.toString());
    }

    /**
     * Verifies if this instance dispatches at least one event.
     */
    default boolean dispatchesEvents() {
        return !events().isEmpty();
    }

    /**
     * Checks if this dispatcher can dispatch the given event.
     *
     * <p>By default, all events are permitted. Implementations may change this behavior to reject
     * certain events as early as possible.
     *
     * @param envelope
     *         event to dispatch
     * @return {@code true} if this dispatcher can dispatch the given event, {@code false} otherwise
     */
    default boolean canDispatchEvent(EventEnvelope envelope) {
        return true;
    }
}
