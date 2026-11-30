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
import io.spine.server.bus.MulticastDispatcher;
import io.spine.server.entity.model.StateClass;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

/**
 * {@code EventDispatcher} delivers events to {@linkplain EventReceiver receiving} objects.
 */
public interface EventDispatcher
        extends MulticastDispatcher<EventClass, EventEnvelope> {

    /**
     * Obtains classes of all events processed by this dispatcher.
     */
    default ImmutableSet<EventClass> eventClasses() {
        return messageClasses();
    }

    /**
     * Obtains the entity states whose updates this dispatcher takes.
     *
     * <p>A dispatcher takes the updates of a state from the Bounded Context that serves
     * the entity, whichever context it is. The updates come as {@code EntityStateChanged}
     * events, so the {@linkplain #eventClasses() event classes} of such a dispatcher
     * include {@code EntityStateChanged}.
     *
     * <p>A dispatcher that takes {@code EntityStateChanged} events as such, and no states,
     * gets the updates of all the entities of every context.
     *
     * <p>By default, the set is empty.
     */
    default ImmutableSet<StateClass<?>> stateClasses() {
        return ImmutableSet.of();
    }

    /**
     * Tells if this dispatcher takes the events that come from other Bounded Contexts.
     *
     * <p>By default, a dispatcher takes the events of its classes no matter which context
     * posts them, and the updates of its {@linkplain #stateClasses() states} from the context
     * that serves the entity. A dispatcher that must see only what happens in its own context
     * returns {@code false}.
     */
    default boolean takesEventsOfOtherContexts() {
        return true;
    }

    /**
     * Verifies if this instance dispatches at least one event.
     */
    default boolean dispatchesEvents() {
        return !eventClasses().isEmpty();
    }
}
