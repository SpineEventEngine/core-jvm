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
     * <p>The types are kept by their names, because contexts may write the same type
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
