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
import com.google.common.collect.SetMultimap;
import io.spine.protobuf.AnyPacker;
import io.spine.server.event.EventDispatcher;
import io.spine.server.transport.ChannelId;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

import static io.spine.server.transport.MessageChannel.channelIdFor;

/**
 * Sends and receives the {@code external} domain events.
 *
 * <p>Publishes the domain events of the parent Bounded Context to those Bounded Contexts that
 * requested them for their receptors.
 *
 * <p>Receives the domain events from other Bounded Contexts and posts them to the domestic
 * bus treating them as {@code external}.
 */
final class EventsExchange extends AbstractExchange {

    private final BusAdapter bus;

    /**
     * The registered dispatchers that take the events of each class from other contexts.
     *
     * <p>All such dispatchers of a class share one observer of the channel of the class.
     * The observer is removed only when the last of them is unregistered.
     *
     * <p>Guarded by this exchange.
     */
    private final SetMultimap<EventClass, EventDispatcher> registrations = HashMultimap.create();

    /**
     * Creates a new exchange that uses the passed link.
     */
    EventsExchange(TransportLink link, BusAdapter bus) {
        super(link);
        this.bus = bus;
    }

    /**
     * Publishes the given event via this exchange.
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
        if (event.isExternal()) {
            return;
        }
        var channelId = toChannelId(event.messageClass());
        var outerObject = event.outerObject();
        var msg = ExternalMessages.of(outerObject, context());
        var publisher = publisher(channelId);
        publisher.publish(AnyPacker.pack(event.id()), msg);
    }

    /**
     * Registers a local dispatcher that would like to receive the {@code external} events
     * through this exchange.
     *
     * @param dispatcher
     *         the dispatcher to register
     */
    synchronized void register(EventDispatcher dispatcher) {
        Iterable<EventClass> receivedTypes = dispatcher.externalEventClasses();
        for (var cls : receivedTypes) {
            registrations.put(cls, dispatcher);
            var channelId = toChannelId(cls);
            var subscriber = subscriber(channelId);
            var observer = observerFor(cls);
            subscriber.addObserver(observer);
        }
    }

    /**
     * Unregisters a local dispatcher in case it should no longer receive its
     * {@code external} events via this exchange.
     *
     * <p>Keeps observing the events of a class while other registered dispatchers take them.
     * Does nothing for a class for which the dispatcher is not registered.
     *
     * @param dispatcher
     *         the dispatcher to unregister
     */
    synchronized void unregister(EventDispatcher dispatcher) {
        Iterable<EventClass> externalEvents = dispatcher.externalEventClasses();
        for (var cls : externalEvents) {
            var wasRegistered = registrations.remove(cls, dispatcher);
            var othersRemain = registrations.containsKey(cls);
            if (!wasRegistered || othersRemain) {
                continue;
            }
            var channelId = toChannelId(cls);
            var subscriber = subscriber(channelId);
            var observer = observerFor(cls);
            subscriber.removeObserver(observer);
        }
    }

    /**
     * Creates a new observer for a particular type of events.
     */
    private IncomingEventObserver observerFor(EventClass eventType) {
        var observer = new IncomingEventObserver(context(), eventType, bus);
        return observer;
    }

    /**
     * Creates an ID of the channel that will transmit the events of the given class.
     */
    private static ChannelId toChannelId(EventClass cls) {
        var targetType = cls.typeUrl();
        return channelIdFor(targetType);
    }
}
