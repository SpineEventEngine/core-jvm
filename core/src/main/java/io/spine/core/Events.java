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

package io.spine.core;

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.annotation.SPI;
import io.spine.base.EventMessage;
import io.spine.string.Stringifier;
import io.spine.string.StringifierRegistry;

import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.base.Identifier.newUuid;
import static io.spine.protobuf.Messages.ensureUnpacked;
import static io.spine.util.Preconditions2.checkNotDefaultArg;

/**
 * Utility class for working with {@link Event} objects.
 */
@SPI
public final class Events {

    /** The stringifier for event IDs. */
    private static final Stringifier<EventId> idStringifier = new EventIdStringifier();

    static {
        StringifierRegistry.instance()
                           .register(idStringifier(), EventId.class);
    }

    /** Prevents instantiation of this utility class. */
    private Events() {
    }

    /**
     * Creates a new {@link EventId} based on random UUID.
     *
     * @return new UUID-based event ID
     */
    public static EventId generateId() {
        var value = newUuid();
        return EventId.newBuilder()
                      .setValue(value)
                      .build();
    }

    /**
     * Extracts an event message if the passed instance is an {@link Event} object or {@link Any},
     * otherwise returns the passed message.
     */
    public static EventMessage ensureMessage(Message eventOrMessage) {
        checkNotNull(eventOrMessage);
        if (eventOrMessage instanceof Event event) {
            return event.enclosedMessage();
        }
        var unpacked = ensureUnpacked(eventOrMessage);
        return (EventMessage) unpacked;
    }

    /**
     * Obtains the stringifier for event IDs.
     */
    public static Stringifier<EventId> idStringifier() {
        return idStringifier;
    }

    /**
     * Ensures that the passed ID is valid.
     *
     * @param id
     *         an ID to check
     * @throws IllegalArgumentException
     *         if the ID string value is empty or blank
     * @deprecated please use {@link io.spine.util.Preconditions2#checkNotDefaultArg(Message)}
     */
    @Deprecated
    public static EventId checkValid(EventId id) {
        checkNotDefaultArg(id);
        return id;
    }

    /**
     * Creates an empty {@link Iterable} over the messages of the type {@code <M>}.
     *
     * <p>This method is useful for returning empty result from reacting methods.
     *
     * @param <M>
     *         the type of messages
     * @return empty {@link Iterable}
     */
    public static <M extends EventMessage> Iterable<M> nothing() {
        return ImmutableList.of();
    }

    /**
     * Marks all the given events as {@code external}.
     *
     * <p>The order of the events is preserved in the output list.
     */
    public static ImmutableList<Event> toExternal(List<Event> events) {
        return events
                .stream()
                .map(Events::toExternal)
                .collect(toImmutableList());
    }

    /**
     * Marks the given event as {@code external}.
     */
    public static Event toExternal(Event event) {
        var externalEvent = event.toBuilder();
        externalEvent.getContextBuilder().setExternal(true);
        return externalEvent.build();
    }

    /**
     * The stringifier of event IDs.
     */
    static class EventIdStringifier extends Stringifier<EventId> {

        @Override
        protected String toString(EventId eventId) {
            var result = eventId.getValue();
            return result;
        }

        @Override
        protected EventId fromString(String str) {
            var result = EventId.newBuilder()
                    .setValue(str)
                    .build();
            return result;
        }
    }
}
