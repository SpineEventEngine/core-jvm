/*
 * Copyright 2022, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package io.spine.server.integration;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Multimap;
import io.spine.core.BoundedContextName;
import io.spine.server.Closeable;
import io.spine.type.TypeName;

import java.util.Collection;
import java.util.Set;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static com.google.common.collect.Multimaps.synchronizedSetMultimap;
import static io.spine.protobuf.AnyPacker.unpack;

/**
 * Reacts on {@code ExternalEventsWanted} sent by other Bounded Contexts
 * and creates the corresponding subscriptions in the underlying bus.
 *
 * @see #handle(ExternalMessage)
 */
final class ObserveWantedEvents extends AbstractChannelObserver implements Closeable {

    private final BoundedContextName boundedContextName;
    private final BusAdapter bus;
    private volatile boolean closed = false;

    /**
     * Current set of message types, requested by other parties via sending the
     * {@linkplain ExternalEventsWanted configuration messages}, mapped to IDs of
     * their origin bounded contexts.
     *
     * <p>The types are kept by their names, because the contexts may write the same type
     * in different forms. See {@link ExternalEventTypeMixin#asTypeName()}.
     *
     * <p>This instance is potentially accessed from different threads.
     * Therefore, it is made concurrency-friendly.
     */
    private final Multimap<TypeName, BoundedContextName> requestedTypes =
            synchronizedSetMultimap(HashMultimap.create());

    ObserveWantedEvents(BoundedContextName context, BusAdapter bus) {
        super(context, ExternalEventsWanted.class);
        this.boundedContextName = context;
        this.bus = bus;
    }

    /**
     * Unpacks {@code ExternalEventsWanted} from the passed {@code ExternalMessage} and
     * handles it by creating local publishers for the requested types and dismissing types
     * that are no longer needed.
     */
    @Override
    public void handle(ExternalMessage message) {
        var origin = message.getBoundedContextName();
        if (origin.equals(contextName())) {
            return;
        }
        var request = unpack(
                message.getOriginalMessage(),
                ExternalEventsWanted.class
        );
        var externalTypes = request.getTypeList()
                .stream()
                .map(ExternalEventType::asTypeName)
                .collect(toImmutableSet());
        addNewSubscriptions(externalTypes, origin);
        clearStaleSubscriptions(externalTypes, origin);
    }

    private void addNewSubscriptions(Iterable<TypeName> types,
                                     BoundedContextName origin) {
        for (var newType : types) {
            var contextsWithSameRequest = requestedTypes.get(newType);
            if (contextsWithSameRequest.isEmpty()) {
                // This item has not been requested by anyone yet.
                // Let's create a subscription.
                registerInAdapter(newType);
            }
            requestedTypes.put(newType, origin);
        }
    }

    private void registerInAdapter(TypeName type) {
        var messageClass = type.toMessageClass();
        bus.register(messageClass);
    }

    private void clearStaleSubscriptions(Collection<TypeName> types,
                                         BoundedContextName origin) {
        var toRemove = findStale(types, origin);
        for (var itemForRemoval : toRemove) {
            var wereNonEmpty = !requestedTypes.get(itemForRemoval)
                                              .isEmpty();
            requestedTypes.remove(itemForRemoval, origin);
            var emptyNow = requestedTypes.get(itemForRemoval)
                                         .isEmpty();
            if (wereNonEmpty && emptyNow) {
                unregisterInAdapter(itemForRemoval);
            }
        }
    }

    private void unregisterInAdapter(TypeName type) {
        var messageClass = type.toMessageClass();
        bus.unregister(messageClass);
    }

    private Set<TypeName> findStale(Collection<TypeName> types,
                                    BoundedContextName origin) {
        ImmutableSet.Builder<TypeName> result = ImmutableSet.builder();

        for (var previouslyRequestedType : requestedTypes.keySet()) {
            var contextsThatRequested =
                    requestedTypes.get(previouslyRequestedType);

            if (contextsThatRequested.contains(origin) &&
                    !types.contains(previouslyRequestedType)) {

                // The `previouslyRequestedType` item is no longer requested
                // by the bounded context with the `origin` name.
                result.add(previouslyRequestedType);
            }
        }
        return result.build();
    }

    @Override
    public String toString() {
        return String.format(
                "Observer of `RequestedEventType`s. Bounded Context name = `%s`.",
                boundedContextName.getValue());
    }

    @Override
    public synchronized boolean isOpen() {
        return !closed;
    }

    /**
     * Removes all the current subscriptions from the local buses.
     */
    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        for (var currentlyRequestedMessage : requestedTypes.keySet()) {
            unregisterInAdapter(currentlyRequestedMessage);
        }
        requestedTypes.clear();
        closed = true;
    }
}
