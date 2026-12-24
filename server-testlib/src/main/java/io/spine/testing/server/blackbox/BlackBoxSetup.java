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

package io.spine.testing.server.blackbox;

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.CommandMessage;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.core.Ack;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.core.Events;
import io.spine.grpc.MemoizingObserver;
import io.spine.server.BoundedContext;
import io.spine.server.commandbus.CommandBus;
import io.spine.server.event.EventBus;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.server.BlackBoxId;
import io.spine.testing.server.TestEventFactory;

import java.util.Collection;
import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Lists.asList;
import static java.util.stream.Collectors.toList;

/**
 * A class that configures a test environment in which {@link BlackBox} is used.
 *
 * <p>The setup may involve:
 * <ul>
 *     <li>posting of commands;
 *     <li>posting of events;
 *     <li>importing of events.
 * </ul>
 */
@VisibleForTesting
final class BlackBoxSetup {

    private final CommandBus commandBus;
    private final EventBus eventBus;
    private final TestActorRequestFactory requestFactory;
    private final TestEventFactory eventFactory;
    private final MemoizingObserver<Ack> observer;

    BlackBoxSetup(BoundedContext context,
                  TestActorRequestFactory requestFactory,
                  MemoizingObserver<Ack> observer) {
        this.commandBus = context.commandBus();
        this.eventBus = context.eventBus();
        this.requestFactory = checkNotNull(requestFactory);
        var defaultProducer = BlackBoxId.newBuilder()
                .setContextName(context.name())
                .build();
        this.eventFactory = eventFactory(requestFactory, defaultProducer);
        this.observer = checkNotNull(observer);
    }

    /**
     * Posts commands to the bounded context.
     *
     * @param commandMessages
     *         a list of {@linkplain CommandMessage command messages}
     *         or {@linkplain Command commands}
     */
    List<Command> postCommands(Collection<CommandMessage> commandMessages) {
        var commands = commandMessages.stream()
                .map(commandOrMessage -> command(commandOrMessage, requestFactory))
                .collect(toList());
        commandBus.post(commands, observer);
        return commands;
    }

    /**
     * Posts events to the bounded context.
     *
     * @param eventMessages
     *         a list of {@linkplain EventMessage event messages} or {@linkplain Event events}
     * @return list of events posted to {@link EventBus}
     */
    List<Event> postEvents(Collection<EventMessage> eventMessages) {
        var events = toEvents(eventMessages, eventFactory);
        eventBus.post(events, observer);
        return events;
    }

    /**
     * Posts events with the specified producer to the bounded context.
     *
     * @param producerId
     *         the {@linkplain io.spine.core.EventContext#getProducerId() producer} for events
     * @param first
     *         the first event to be posted
     * @param rest
     *         other events to be posted, if any
     * @return list of events posted to {@link EventBus}
     */
    List<Event> postEvents(Object producerId, EventMessage first, EventMessage... rest) {
        var eventMessages = asList(first, rest);
        var customFactory = newEventFactory(producerId);
        var events = toEvents(eventMessages, customFactory);
        eventBus.post(events, observer);
        return events;
    }

    /**
     * Posts events to the bounded context.
     *
     * @param domainEvents
     *         a list of {@linkplain EventMessage event messages} or {@linkplain Event events}
     */
    void postExternalEvents(Collection<EventMessage> domainEvents) {
        var events = toEvents(domainEvents, eventFactory);
        postExternal(events);
    }

    void postExternalEvent(Message eventOrMessage) {
        List<Event> event = ImmutableList.of(event(eventOrMessage, eventFactory));
        postExternal(event);
    }

    void postExternal(List<Event> events) {
        var external = Events.toExternal(events);
        eventBus.post(external);
    }

    private static
    List<Event> toEvents(Collection<EventMessage> domainEvents, TestEventFactory factory) {
        return domainEvents
                .stream()
                .map(domainEvent -> event(domainEvent, factory))
                .collect(toList());
    }

    private List<Event> toEvents(Collection<EventMessage> domainEvents) {
        return toEvents(domainEvents, eventFactory);
    }

    /**
     * Generates {@link Event} if the passed instance is an event message. If the passed
     * instance is {@code Event}, returns it.
     *
     * @param eventOrMessage
     *         a domain event message or {@code Event}
     * @return a newly created {@code Event} instance or passed {@code Event}
     */
    private static Event event(Message eventOrMessage, TestEventFactory eventFactory) {
        if (eventOrMessage instanceof Event event) {
            return event;
        }
        var message = (EventMessage) eventOrMessage;
        return eventFactory.createEvent(message);
    }

    private Event event(Message eventOrMessage) {
        return event(eventOrMessage, eventFactory);
    }

    /**
     * Generates a {@link Command} from a {@link CommandMessage}.
     *
     * <p>If the passed message is a {@link Command}, does nothing.
     *
     * @param commandOrMessage
     *         a command or command message
     * @param requestFactory
     *         the factory to produce commands with
     * @return a {@code Command}
     */
    @VisibleForTesting
    static Command command(Message commandOrMessage,
                           TestActorRequestFactory requestFactory) {
        if (commandOrMessage instanceof Command command) {
            return command;
        }
        var message = (CommandMessage) commandOrMessage;
        return requestFactory.command()
                             .create(message);
    }

    /**
     * Creates a new instance of {@link TestEventFactory} that supplies the passed value
     * of the {@linkplain io.spine.core.EventContext#getProducerId() event producer ID}.
     *
     * @param producerId
     *         can be {@code Integer}, {@code Long}, {@link String}, or {@code Message}
     */
    private TestEventFactory newEventFactory(Object producerId) {
        checkNotNull(producerId);
        var id = producerId instanceof Any any
                 ? any
                 : Identifier.pack(producerId);
        return TestEventFactory.newInstance(id, requestFactory);
    }

    /**
     * Creates a new {@link io.spine.server.event.EventFactory event factory} for tests which uses
     * the actor and the origin from the provided {@link io.spine.client.ActorRequestFactory
     * request factory}.
     *
     * @param requestFactory
     *         a request factory bearing the actor and able to provide an origin for
     *         factory generated events
     * @param defaultProducer
     *         the ID of the default event producer
     * @return a new event factory instance
     */
    private static TestEventFactory eventFactory(TestActorRequestFactory requestFactory,
                                                 BlackBoxId defaultProducer) {
        return TestEventFactory.newInstance(defaultProducer, requestFactory);
    }
}
