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

import io.spine.annotation.Internal;
import io.spine.core.BoundedContextName;
import io.spine.server.BoundedContext;
import io.spine.server.Closeable;
import io.spine.server.ContextAware;
import io.spine.server.ServerEnvironment;
import io.spine.server.entity.model.StateClass;
import io.spine.server.event.EventDispatcher;
import io.spine.server.transport.PublisherHub;
import io.spine.server.transport.SubscriberHub;
import io.spine.server.transport.TransportFactory;
import io.spine.server.type.EventEnvelope;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

/**
 * Dispatches {@linkplain ExternalMessage external messages} from and to a Bounded Context with
 * which this broker is associated.
 *
 * <p>In a multi-component environment messages may travel across components from one
 * Bounded Context to another. Accordingly, an {@code IntegrationBroker} is available as a part
 * of a Bounded Context.
 *
 * <p>An {@code IntegrationBroker} is always based upon {@linkplain TransportFactory transport}
 * that delivers messages from and to it. For several Bounded Contexts to communicate, their brokers
 * have to share the transport. Typically, that would be a single message queue.
 *
 * <p>{@code IntegrationBroker}s communicate with each other in order to keep the whole list of
 * wanted external events and their potential sources (Bounded Contexts) up-to-date.
 * They use two special messages for this:
 * <ul>
 *     <li>{@link BoundedContextOnline} is sent when a broker (and through it, its Bounded Context)
 *     is connected to the transport
 *     <li>{@link ExternalEventsWanted} is sent
 *     <ul>
 *         <li>in response to {@link BoundedContextOnline} sent by other brokers;
 *         <li>when the collection of external events is updated inside of a Bounded Context.
 *     </ul>
 * </ul>
 *
 * <p><b>Receiving</b>
 *
 * <p>The messages from external components received by an {@code IntegrationBroker} via
 * the transport are propagated into the Bounded Context via the domestic {@code EventBus}.
 *
 * <p><b>Publishing</b>
 *
 * <p>The messages requested by other parties are published from the domestic
 * {@code EventBus} with the help of special dispatchers: a {@link DomesticEventPublisher} for
 * an event type, and a {@link StateUpdatePublisher} for the updates of an entity state type.
 *
 * <p><b>Sample Usage</b>
 *
 * <p>Bounded Context "Projects" has a projection with an event receptor:
 * <pre>
 * {@code
 * public class ProjectListView extends Projection<...>  {
 *
 *     {@literal @}Subscribe
 *      public void on(UserDeleted event) {
 *          // Remove the projects that belong to this user.
 *          // ...
 *      }
 *  }
 *  }
 * </pre>
 *
 * <p>A receptor takes the events of its type no matter which Bounded Context posts them.
 * So, upon a registration of the corresponding repository for this projection in the context,
 * the broker associated with that context is informed that one more event type is needed.
 * It sends out an updated {@code ExternalEventsWanted} saying that {@code UserDeleted}
 * events are needed too.
 *
 * <p>Let's say the second Context is "Users". Its broker will receive
 * the {@code ExternalEventsWanted} sent by "Projects". To handle it, it will create a bridge
 * between "Users"'s Event Bus (which may eventually be transmitting a {@code UserDeleted} event)
 * and the {@linkplain ServerEnvironment#transportFactory() transport}.
 *
 * <p>Once {@code UserDeleted} is emitted locally in "Users" context, it will be received
 * by this bridge (as well as other local dispatchers) and published to the external transport by
 * its {@code IntegrationBroker}.
 *
 * <p>The integration broker on the "Projects" side will receive the {@code UserDeleted}
 * external message. The event will be dispatched to the receptor of the projection.
 *
 * <p><b>Several producers</b>
 *
 * <p>Several Contexts may post the events of one type, and a receptor gets the events of
 * all of them. The broker never publishes an event that came from another Context, so
 * the events do not travel back and forth between the Contexts.
 *
 * <p>A System context never asks the broker for events, as its repositories must see only
 * the events of its own domain context.
 *
 * <p><b>Updates of entity states</b>
 *
 * <p>A subscriber to an entity state takes the updates of the state from the Context that
 * serves the entity, whichever Context it is. The broker asks other Contexts for the updates
 * by the state type, and only the Context that serves the entity has any to publish. So
 * a Context gets only the updates of the states that its receptors take. If the Context serves
 * the entity itself, the subscriber gets the updates from the System context of that Context,
 * and the broker has nothing to publish for it.
 */
@Internal
public final class IntegrationBroker implements ContextAware, Closeable {

    private @MonotonicNonNull SubscriberHub subscriberHub;
    private @MonotonicNonNull PublisherHub publisherHub;

    private @MonotonicNonNull BoundedContextName contextName;

    private @MonotonicNonNull ConfigExchange config;
    private @MonotonicNonNull EventsExchange events;

    /**
     * {@inheritDoc}
     *
     * <p>Connects the broker to the transport of the context.
     */
    @Override
    public void registerWith(BoundedContext context) {
        checkNotRegistered();
        var transportFactory = context.internalAccess()
                                      .transportFactory();
        this.subscriberHub = new SubscriberHub(transportFactory);
        this.publisherHub = new PublisherHub(transportFactory);
        this.contextName = context.name();

        var bus = new BusAdapter(this, context.eventBus());
        var link = new TransportLink(contextName, subscriberHub, publisherHub);
        config = new ConfigExchange(link);
        events = new EventsExchange(link, bus);
        config.transmitRequestedEventsFrom(bus);
        runStatusExchange(link);
    }

    private void runStatusExchange(TransportLink link) {
        var statuses = new StatusExchange(link);
        statuses.onBoundedContextOnline((msg) -> config.requestWantedEvents());
        statuses.declareOnlineStatus();
    }

    @Override
    public boolean isRegistered() {
        return contextName != null;
    }

    /**
     * Publishes the given event for other Bounded Contexts.
     *
     * @param event
     *         event to publish
     */
    @Internal
    public void publish(EventEnvelope event) {
        events.publish(event);
    }

    /**
     * Publishes the given update of an entity state for other Bounded Contexts.
     *
     * @param update
     *         the {@code EntityStateChanged} event to publish
     * @param state
     *         the class of the updated entity state
     */
    void publishUpdate(EventEnvelope update, StateClass<?> state) {
        events.publishUpdate(update, state);
    }

    /**
     * Registers a local dispatcher that is subscribed to {@code external} messages.
     *
     * <p>Tells other Bounded Contexts which messages this context now wants.
     *
     * @param dispatcher
     *         the dispatcher to register
     */
    public void register(EventDispatcher dispatcher) {
        events.register(dispatcher);
        updateWantedTypes();
    }

    /**
     * Unregisters a local dispatcher that should no longer be subscribed
     * to {@code external} messages.
     *
     * <p>Tells other Bounded Contexts which messages this context now wants. Does nothing if
     * the broker is already closed.
     *
     * @param dispatcher
     *         the dispatcher to unregister
     */
    public void unregister(EventDispatcher dispatcher) {
        if (!isOpen()) {
            return;
        }
        events.unregister(dispatcher);
        updateWantedTypes();
    }

    /**
     * Closes the channels that no longer have observers, and tells other Bounded Contexts
     * the types of the messages of the remaining channels.
     *
     * <p>Registering or unregistering a dispatcher may switch the channels that the context
     * observes, for example, from the channels of entity state types to the channel of all
     * the updates, and back.
     */
    private void updateWantedTypes() {
        subscriberHub.closeStaleChannels();
        config.notifyTypesChanged();
    }

    /**
     * Removes all subscriptions and closes all the underlying transport channels.
     *
     * <p>Does nothing if the broker is not registered with a context, as it has
     * no channels then.
     */
    @Override
    public void close() {
        if (config != null) {
            config.close();
        }
        if (subscriberHub != null) {
            subscriberHub.close();
        }
        if (publisherHub != null) {
            publisherHub.close();
        }
    }

    /**
     * Tells if the broker is registered with a context and is not closed yet.
     */
    @Override
    public boolean isOpen() {
        return subscriberHub != null && subscriberHub.isOpen();
    }

    @Override
    public String toString() {
        return "`IntegrationBroker` of <" + contextName.getValue() + '>';
    }
}
