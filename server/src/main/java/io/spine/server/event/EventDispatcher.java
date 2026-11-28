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
     * Obtains classes of the events that this dispatcher takes from other Bounded Contexts.
     *
     * <p>By default, a dispatcher takes the events of all its classes from every context.
     * A dispatcher that must see only the events of its own context returns an empty set.
     */
    default ImmutableSet<EventClass> externalEventClasses() {
        return eventClasses();
    }

    /**
     * Obtains classes of the events that this dispatcher takes from its own Bounded Context.
     *
     * <p>By default, these are all the classes of the events of this dispatcher.
     */
    default ImmutableSet<EventClass> domesticEventClasses() {
        return eventClasses();
    }

    /**
     * Verifies if this instance dispatches at least one event.
     */
    default boolean dispatchesEvents() {
        return !eventClasses().isEmpty();
    }

    /**
     * Verifies if this instance dispatches at least one external event.
     */
    default boolean dispatchesExternalEvents() {
        return !externalEventClasses().isEmpty();
    }
}
