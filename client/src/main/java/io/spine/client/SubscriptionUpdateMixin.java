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

package io.spine.client;

import com.google.common.collect.ImmutableList;
import io.spine.annotation.GeneratedMixin;
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;

import java.util.List;

import static com.google.common.collect.ImmutableList.toImmutableList;

/**
 * Extends {@link SubscriptionUpdate} with useful methods.
 */
@GeneratedMixin
interface SubscriptionUpdateMixin {

    @SuppressWarnings("override") // for generated code
    EntityUpdates getEntityUpdates();

    @SuppressWarnings("override") // for generated code
    EventUpdates getEventUpdates();

    /**
     * Obtains the entity state at the given index.
     *
     * @throws IndexOutOfBoundsException
     *         if the index is out of the range of entities returned by this update
     */
    default EntityState<?> state(int index) {
        var stateUpdate = getEntityUpdates().getUpdateList().get(index);
        var result = (EntityState<?>) AnyPacker.unpack(stateUpdate.getState());
        return result;
    }

    /**
     * Obtains an immutable list of stored entity states.
     */
    default List<EntityState<?>> states() {
        var stateUpdates = getEntityUpdates().getUpdateList();
        ImmutableList<EntityState<?>> result = stateUpdates.stream()
                .map(EntityStateUpdate::getState)
                .map(AnyPacker::unpack)
                .map((s) -> (EntityState<?>) s)
                .collect(toImmutableList());
        return result;
    }

    /**
     * Obtains the event at the given index.
     *
     * @throws IndexOutOfBoundsException
     *         if the index is out of the range of events returned by this update
     */
    default Event event(int index) {
        var result = getEventUpdates().getEvent(index);
        return result;
    }

    /**
     * Obtains an immutable list of stored events.
     */
    default List<Event> events() {
        var events = getEventUpdates().getEventList();
        var result = ImmutableList.copyOf(events);
        return result;
    }

    /**
     * Obtains an immutable list of stored event messages.
     */
    default List<EventMessage> eventMessages() {
        var result = events().stream()
                .map(Event::getMessage)
                .map(AnyPacker::unpack)
                .map(EventMessage.class::cast)
                .collect(toImmutableList());
        return result;
    }
}
