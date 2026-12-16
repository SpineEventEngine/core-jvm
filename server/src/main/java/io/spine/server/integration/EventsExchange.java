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

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.SetMultimap;
import com.google.protobuf.Message;
import io.spine.base.EntityState;
import io.spine.protobuf.AnyPacker;
import io.spine.server.entity.model.StateClass;
import io.spine.server.event.EventDispatcher;
import io.spine.server.event.StateUpdateDispatcher;
import io.spine.server.transport.ChannelId;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.type.TypeName;

import java.util.HashSet;
import java.util.Set;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static io.spine.server.transport.MessageChannel.channelIdFor;

/**
 * Sends and receives the domain events and the updates of entity states that Bounded Contexts
 * take from each other.
 *
 * <p>Publishes the events of the parent Bounded Context to those Bounded Contexts that
 * requested them for their receptors.
 *
 * <p>Receives the events from other Bounded Contexts and posts them to the domestic
 * bus treating them as {@code external}.
 *
 * <p>Each channel of the exchange is named after a message type. A channel of an event type
 * carries the events of the type. A channel of an entity state type carries the updates
 * of the state, which are {@code EntityStateChanged} events. So a context gets only
 * the updates of the states that its receptors take, and only the context that serves
 * the entities publishes them.
 *
 * <p>The channel of {@code EntityStateChanged} carries the updates of all the entity states.
 * While a dispatcher of the context takes these events as such, the exchange does not observe
 * the channels of state types, which would deliver the same updates once more.
 */
final class EventsExchange extends AbstractExchange {

    private final BusAdapter bus;

    /**
     * The registered dispatchers that take the messages of each channel from other contexts.
     *
     * <p>The key is the type that names the channel: an event type, or an entity state type.
     * All such dispatchers of a channel share one observer of the channel. The observer is
     * removed only when the last of them is unregistered.
     *
     * <p>Guarded by this exchange.
     */
    private final SetMultimap<Class<? extends Message>, EventDispatcher> registrations =
            HashMultimap.create();

    /**
     * The types of the channels that this exchange observes.
     *
     * <p>Guarded by this exchange.
     */
    private final Set<Class<? extends Message>> observed = new HashSet<>();

    /**
     * Creates a new exchange that uses the passed link.
     */
    EventsExchange(TransportLink link, BusAdapter bus) {
        super(link);
        this.bus = bus;
    }

    /**
     * Publishes the given event via the channel of its type.
     *
     * <p>Does nothing for an event that came from another Bounded Context, so that events do
     * not travel back and forth between the contexts. A context may take the events of a type
     * that it posts too, so the subscribed types alone cannot tell whether an event came
     * from elsewhere.
     *
     * @param event
     *         event to publish
     */
    void publish(EventEnvelope event) {
        publish(event, event.messageClass().value());
    }

    /**
     * Publishes the given update of an entity state via the channel of the state type.
     *
     * <p>Does nothing for an update that came from another Bounded Context.
     *
     * @param update
     *         the {@code EntityStateChanged} event to publish
     * @param state
     *         the class of the updated entity state
     */
    void publishUpdate(EventEnvelope update, StateClass<?> state) {
        publish(update, state.value());
    }

    private void publish(EventEnvelope event, Class<? extends Message> channelType) {
        if (event.isExternal()) {
            return;
        }
        var channelId = toChannelId(channelType);
        var outerObject = event.outerObject();
        var msg = ExternalMessages.of(outerObject, context());
        var publisher = publisher(channelId);
        publisher.publish(AnyPacker.pack(event.id()), msg);
    }

    /**
     * Registers a local dispatcher that would like to receive the events and the updates
     * of entity states of other contexts through this exchange.
     *
     * @param dispatcher
     *         the dispatcher to register
     */
    synchronized void register(EventDispatcher dispatcher) {
        for (var type : channelTypes(dispatcher)) {
            registrations.put(type, dispatcher);
        }
        observeWantedChannels();
    }

    /**
     * Unregisters a local dispatcher in case it should no longer receive the events and
     * the updates of entity states of other contexts via this exchange.
     *
     * <p>Keeps observing a channel while other registered dispatchers take its messages.
     * Does nothing for a channel for which the dispatcher is not registered.
     *
     * @param dispatcher
     *         the dispatcher to unregister
     */
    synchronized void unregister(EventDispatcher dispatcher) {
        for (var type : channelTypes(dispatcher)) {
            registrations.remove(type, dispatcher);
        }
        observeWantedChannels();
    }

    /**
     * Makes the observed channels match the registered dispatchers.
     */
    private void observeWantedChannels() {
        var wanted = wantedChannels();
        for (var type : ImmutableSet.copyOf(observed)) {
            if (!wanted.contains(type)) {
                subscriber(toChannelId(type)).removeObserver(observerFor(type));
                observed.remove(type);
            }
        }
        for (var type : wanted) {
            if (observed.add(type)) {
                subscriber(toChannelId(type)).addObserver(observerFor(type));
            }
        }
    }

    /**
     * Obtains the types of the channels that the registered dispatchers need.
     *
     * <p>Leaves out the channels of entity state types while a dispatcher takes
     * {@code EntityStateChanged} events as such: their channel carries the updates of
     * all the states.
     */
    private ImmutableSet<Class<? extends Message>> wantedChannels() {
        var types = registrations.keySet();
        var allUpdates = types.contains(EntityStateChanged.class);
        return types.stream()
                .filter(type -> !(allUpdates && EntityState.class.isAssignableFrom(type)))
                .collect(toImmutableSet());
    }

    /**
     * Obtains the types of the channels through which the passed dispatcher takes
     * the messages of other contexts.
     *
     * <p>These are the types of the events of the dispatcher, and the types of the entity
     * states whose updates it takes. The updates travel on the channels of their state
     * types, not on the channel of {@code EntityStateChanged}. A dispatcher that takes
     * {@code EntityStateChanged} events as such, and no states, gets the updates of all
     * the entities on the channel of the event.
     */
    private static ImmutableSet<Class<? extends Message>> channelTypes(EventDispatcher dispatcher) {
        var states = dispatcher instanceof StateUpdateDispatcher stateDispatcher
                     ? stateDispatcher.stateClasses()
                     : ImmutableSet.<StateClass<?>>of();
        var takesStates = !states.isEmpty();
        ImmutableSet.Builder<Class<? extends Message>> result = ImmutableSet.builder();
        for (var cls : dispatcher.eventClasses()) {
            var stateUpdates = takesStates && cls.isEntityStateChanged();
            if (!stateUpdates) {
                result.add(cls.value());
            }
        }
        for (var state : states) {
            result.add(state.value());
        }
        return result.build();
    }

    /**
     * Creates a new observer of the channel of the given type.
     */
    private IncomingEventObserver observerFor(Class<? extends Message> channelType) {
        var observer = new IncomingEventObserver(context(), channelType, bus);
        return observer;
    }

    /**
     * Creates an ID of the channel named after the given type.
     */
    private static ChannelId toChannelId(Class<? extends Message> channelType) {
        var targetType = TypeName.of(channelType);
        return channelIdFor(targetType);
    }
}
