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

import io.spine.server.Closeable;
import io.spine.server.transport.ChannelId;
import io.spine.type.TypeName;

import java.util.Collection;
import java.util.HashSet;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static io.spine.server.transport.MessageChannel.channelIdFor;

/**
 * Tells other Bounded Contexts about the {@code external} domain events requested for subscription
 * in this Bounded Context, and listens to similar messages from other Bounded Contexts.
 */
final class ConfigExchange extends SingleChannelExchange implements Closeable {

    private boolean closed = false;

    /**
     * ID of the channel used to exchange the {@code ExternalEventsWanted} messages.
     */
    private static final ChannelId CHANNEL = channelIdFor(TypeName.of(ExternalEventsWanted.class));

    /**
     * Routine that performs the broadcast from this Context to other Bounded Contexts.
     */
    private final BroadcastWantedEvents broadcast;

    /**
     * The observers that listen to {@code ExternalEventsWanted} sent by other contexts.
     */
    private final Collection<ObserveWantedEvents> observers = new HashSet<>();

    /**
     * Creates a new exchange with the passed link.
     */
    ConfigExchange(TransportLink link) {
        super(link);
        this.broadcast = new BroadcastWantedEvents(link.context(), publisher());
    }

    /**
     * Starts observing the {@link ExternalEventsWanted} messages sent by other Bounded Contexts
     * and, if applicable, creates the corresponding subscriptions in passed {@code bus}.
     *
     * <p>After such subscriptions are created, the matching events travelling through the bus
     * will be transmitted to other Bounded Contexts via this exchange.
     */
    void transmitRequestedEventsFrom(BusAdapter bus) {
        var observer = new ObserveWantedEvents(context(), bus);
        subscriber().addObserver(observer);
        observers.add(observer);
    }

    @Override
    ChannelId channel() {
        return CHANNEL;
    }

    /**
     * Sends out the collection of the domain events that this Bounded Context would like
     * to receive as {@code external}.
     */
    void requestWantedEvents() {
        broadcast.send();
    }

    /**
     * Notifies other Bounded Contexts that this Bounded Context now requests
     * a different set of event types.
     *
     * <p>Sends out an instance of {@link ExternalEventsWanted} for that purpose.
     */
    void notifyTypesChanged() {
        var eventTypes = subscriptionChannels()
                .stream()
                .map(ConfigExchange::typeOfTransmittedEvents)
                .collect(toImmutableSet());
        broadcast.onEventsChanged(eventTypes);
    }

    /**
     * Interprets the channel as the one transmitting external events, and extracts
     * the external event type from the ID value.
     */
    private static ExternalEventType typeOfTransmittedEvents(ChannelId channel) {
        return ExternalEventType.newBuilder()
                .setTypeName(channel.getTargetType())
                .build();
    }

    @Override
    public boolean isOpen() {
        return !closed;
    }

    /**
     * Closes all the observers previously created within this exchange, and notifies other
     * Bounded Contexts that no more {@code external} events are requested by the current
     * Bounded Context.
     */
    @Override
    public void close() {
        observers.forEach(ObserveWantedEvents::close);
        notifyTypesChanged();
    }
}
