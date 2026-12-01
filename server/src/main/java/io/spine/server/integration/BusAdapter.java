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

package io.spine.server.integration;

import com.google.protobuf.Message;
import io.grpc.stub.StreamObserver;
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.core.Ack;
import io.spine.core.Event;
import io.spine.logging.WithLogging;
import io.spine.server.entity.EntityVisibility;
import io.spine.server.entity.model.StateClass;
import io.spine.server.event.EventBus;
import io.spine.server.event.EventDispatcher;
import io.spine.server.type.EventClass;

import static io.spine.core.Events.toExternal;
import static java.lang.String.format;

/**
 * An adapter between the {@link IntegrationBroker} and the {@link EventBus}.
 */
final class BusAdapter implements WithLogging {

    private final IntegrationBroker broker;

    /**
     * The wrapped local event bus.
     */
    private final EventBus targetBus;

    BusAdapter(IntegrationBroker broker, EventBus targetBus) {
        this.broker = broker;
        this.targetBus = targetBus;
    }

    void dispatch(Event event, StreamObserver<Ack> ackObserver) {
        targetBus.post(toExternal(event), ackObserver);
    }

    /**
     * Starts publishing the messages of the given class to other contexts.
     *
     * <p>Does nothing for an {@code INTERNAL} entity state: its updates stay in this context.
     */
    void register(Class<? extends Message> messageClass) {
        if (isInternalState(messageClass)) {
            logger().atWarning().log(() -> format(
                    "Another Bounded Context asked for the updates of `%s`." +
                            " The state is `INTERNAL`, so its updates are not published.",
                    messageClass.getName()));
            return;
        }
        var dispatcher = createDispatcher(messageClass);
        targetBus.register(dispatcher);
    }

    /**
     * Stops publishing the messages of the given class to other contexts.
     */
    void unregister(Class<? extends Message> messageClass) {
        if (isInternalState(messageClass)) {
            return;
        }
        var dispatcher = createDispatcher(messageClass);
        targetBus.unregister(dispatcher);
    }

    /**
     * Tells if the given class is an {@code INTERNAL} entity state.
     */
    @SuppressWarnings("unchecked") // Checked logically.
    static boolean isInternalState(Class<? extends Message> messageClass) {
        if (!EntityState.class.isAssignableFrom(messageClass)) {
            return false;
        }
        var stateClass = (Class<? extends EntityState<?>>) messageClass;
        return EntityVisibility.of(stateClass)
                               .map(EntityVisibility::isInternal)
                               .orElse(false);
    }

    /**
     * Creates a dispatcher suitable for the wrapped local bus, dispatching the messages of
     * the given class.
     *
     * <p>The created dispatcher is serving as a listener, notifying the {@code IntegrationBroker}
     * of the messages that are requested by the collaborators outside this bounded context.
     *
     * <p>A class of an entity state stands for the updates of the state. The created dispatcher
     * then publishes the {@code EntityStateChanged} events of this state type.
     *
     * @param messageClass
     *         the class of an event, or of an entity state, to be dispatched by
     *         the created dispatcher
     * @return a dispatcher for the local bus
     */
    @SuppressWarnings("unchecked") // Logically checked.
    private EventDispatcher createDispatcher(Class<? extends Message> messageClass) {
        if (EntityState.class.isAssignableFrom(messageClass)) {
            var stateType = (Class<? extends EntityState<?>>) messageClass;
            return new StateUpdatePublisher(broker, StateClass.of(stateType));
        }
        var eventClass = (Class<? extends EventMessage>) messageClass;
        var eventType = EventClass.from(eventClass);
        return new DomesticEventPublisher(broker, eventType);
    }
}
