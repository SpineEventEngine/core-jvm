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

import io.spine.server.bus.DispatcherRegistry;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

import java.util.Set;
import java.util.function.BiPredicate;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The registry of objects that dispatch event to handlers.
 *
 * <p>There can be multiple dispatchers per event class.
 */
public final class EventDispatcherRegistry
        extends DispatcherRegistry<EventClass, EventEnvelope, EventDispatcher> {

    @Override
    public void register(EventDispatcher dispatcher) {
        checkNotNull(dispatcher);
        Set<EventClass> eventClasses = dispatcher.messageClasses();
        checkNotEmpty(dispatcher, eventClasses);

        super.register(dispatcher);
    }

    @Override
    public void unregister(EventDispatcher dispatcher) {
        checkNotNull(dispatcher);
        Set<EventClass> eventClasses = dispatcher.messageClasses();
        checkNotEmpty(dispatcher, eventClasses);

        super.unregister(dispatcher);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides in order to expose itself to
     * {@linkplain EventBus#dispatchersOf(EventClass) EventBus}.
     */
    @Override
    protected Set<EventDispatcher> dispatchersOf(EventClass messageClass) {
        return super.dispatchersOf(messageClass);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides to expose the method to {@link EventBus#registeredEventClasses() EventBus}.
     */
    @Override
    protected Set<EventClass> registeredMessageClasses() {
        return super.registeredMessageClasses();
    }

    /**
     * Tells whether the passed envelope can be dispatched to the passed dispatcher according
     * to the envelope attributes.
     *
     * <p>An event that came from another Bounded Context may be dispatched only to
     * a dispatcher that {@linkplain EventDispatcher#takesEventsOfOtherContexts() takes
     * the events of other contexts}. An event posted in this context may be dispatched to
     * any dispatcher of its class.
     *
     * @return the predicate filtering out the pairs of {@linkplain EventEnvelope envelopes}
     *         and {@linkplain EventDispatcher dispatchers} in which the dispatching is not allowed
     */
    @Override
    protected final BiPredicate<EventEnvelope, EventDispatcher> attributeFilter() {
        return (envelope, dispatcher) ->
                !envelope.isExternal() || dispatcher.takesEventsOfOtherContexts();
    }

    /**
     * Ensures that the dispatcher forwards at least one event.
     *
     * @throws IllegalArgumentException if the dispatcher returns empty set of event classes
     * @throws NullPointerException     if the dispatcher returns null set
     */
    private void checkNotEmpty(EventDispatcher dispatcher, Set<EventClass> messageClasses) {
        checkArgument(!messageClasses.isEmpty(),
                      "%s: No message types are forwarded by this dispatcher: %s",
                      getClass().getName(),  dispatcher);
    }
}
