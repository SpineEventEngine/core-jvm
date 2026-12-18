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

package io.spine.server.delivery;

import com.google.common.collect.Sets;
import com.google.protobuf.Duration;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.Time;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.delivery.InboxMessageStatus.DELIVERED;
import static io.spine.server.delivery.InboxMessageStatus.TO_CATCH_UP;
import static java.util.stream.Collectors.toList;

/**
 * A mutable wrapper for the {@link InboxMessage}s to be dispatched in scope of a
 * {@link DeliveryStage}.
 *
 * <p>Collects the state updates of the messages and allows one to flush the pending changes to the
 * respective {@link InboxStorage} in a bulk.
 *
 * <p>By accessing the {@linkplain DeliveredMessagesCache cache}, knows which messages were marked
 * delivered by the instances of {@code Conveyor} in the previous {@code DeliveryStage}s.
 */
final class Conveyor implements Iterable<InboxMessage> {

    private final Map<InboxMessageId, InboxMessage> messages = new LinkedHashMap<>();
    private final DeliveredMessagesCache deliveredMessagesCache;
    private final Set<InboxMessageId> dirtyMessages = new HashSet<>();
    private final Set<InboxMessage> removals = new HashSet<>();
    private final Set<InboxMessage> duplicates = new HashSet<>();

    /**
     * Creates an instance of conveyor with the messages to process and the cache of the previously
     * delivered messages.
     *
     * @param messages
     *         messages to process
     * @param deliveredMessagesCache
     *         cache of the previously delivered messages
     */
    Conveyor(Collection<InboxMessage> messages, DeliveredMessagesCache deliveredMessagesCache) {
        this.deliveredMessagesCache = deliveredMessagesCache;
        for (var message : messages) {
            this.messages.put(message.getId(), message);
        }
    }

    /**
     * Creates a new iterator over the contents.
     */
    @Override
    public Iterator<InboxMessage> iterator() {
        return new ArrayList<>(messages.values()).iterator();
    }

    /**
     * Marks the passed message as {@link InboxMessageStatus#DELIVERED DELIVERED}.
     *
     * <p>The change made will be reflected in the storage upon the next
     * {@link #flushTo(InboxStorage) flushTo(InboxStorage)} invocation.
     */
    void markDelivered(InboxMessage message) {
        changeStatus(message, DELIVERED);
        deliveredMessagesCache.recordDelivered(message);
    }

    /**
     * Marks all the passed messages as {@link InboxMessageStatus#DELIVERED DELIVERED}.
     *
     * <p>Produces the bulk change to the storage, pending until the next
     * {@link #flushTo(InboxStorage) flushTo(InboxStorage)} invocation.
     */
    void markDelivered(Collection<InboxMessage> messages) {
        for (var message : messages) {
            markDelivered(message);
        }
    }

    /**
     * Removes the passed message from the conveyor and marks it for removal from the storage once
     * {@link #flushTo(InboxStorage) flushTo(InboxStorage)} is called.
     */
    void remove(InboxMessage message) {
        messages.remove(message.getId());
        removals.add(message);
        dirtyMessages.remove(message.getId());
    }

    /**
     * Marks the passed message as a duplicate and removes it from the conveyor.
     *
     * <p>The message is going to be removed from the storage once {@link #flushTo(InboxStorage)
     * flushTo(InboxStorage)} is called.
     */
    void markDuplicateAndRemove(InboxMessage message) {
        duplicates.add(message);
        remove(message);
    }

    /**
     * Changes the status of the passed message to {@link InboxMessageStatus#TO_CATCH_UP
     * TO_CATCH_UP}.
     *
     * <p>Produces the change to the storage, pending until the next {@link #flushTo(InboxStorage)
     * flushTo(InboxStorage)} call.
     */
    void markCatchUp(InboxMessage message) {
        changeStatus(message, TO_CATCH_UP);
    }

    /**
     * Runs the job for every message in this conveyor and updates those
     * {@linkplain ConveyorJob#modify(InboxMessage) modified by the job}.
     *
     * @param job
     *         the job to run
     */
    void updateWith(ConveyorJob job) {
        for (var id : messages.keySet()) {
            var message = messages.get(id);
            var modified = job.modify(message);
            modified.ifPresent(
                    inboxMessage -> messages.put(id, inboxMessage)
            );
        }
    }

    private void changeStatus(InboxMessage message, InboxMessageStatus status) {
        var modified = mutableMessage(message.getId())
                .setStatus(status)
                .build();
        messages.put(message.getId(), modified);
        dirtyMessages.add(message.getId());
    }

    /**
     * Finds the message in this conveyor by its identifier and returns it as a {@code Builder}
     * for further modification.
     *
     * <p>If there is no such message in this conveyor, throws a {@link NullPointerException}.
     *
     * @param id
     *         the message to look for
     * @return the builder for the message
     */
    private InboxMessage.Builder mutableMessage(InboxMessageId id) {
        var existingMessage = messages.get(id);
        checkNotNull(existingMessage);
        return existingMessage.toBuilder();
    }

    /**
     * Returns the read-only view on the set of the {@code DispatchingId}s
     * of the {@link InboxMessage}s that are known to be already delivered.
     *
     * <p>This includes both the IDs of messages delivered within the lifetime of this conveyor
     * instance and of the messages delivered
     * {@linkplain Conveyor#Conveyor(Collection, DeliveredMessagesCache) before it}.
     */
    Set<DispatchingId> allDelivered() {
        var recentlyDelivered = recentlyDelivered()
                .map(DispatchingId::new)
                .collect(Collectors.toSet());
        var result = Sets.union(recentlyDelivered, deliveredMessagesCache.allDelivered());
        return result;
    }

    /**
     * Returns the stream of the {@link InboxMessage}s that were delivered in scope of lifetime of
     * this conveyor.
     */
    Stream<InboxMessage> recentlyDelivered() {
        return messages.values()
                       .stream()
                       .filter(m -> m.getStatus() == DELIVERED);
    }

    /**
     * Marks the passed message as such to be kept in its {@code Inbox} for a certain amount of
     * time starting from now.
     *
     * <p>Such an operation may be used to keep the message as a deduplication source.
     */
    void keepForLonger(InboxMessage message, Duration howLongTooKeep) {
        var keepUntil = Timestamps.add(Time.currentTime(), howLongTooKeep);
        var modified = mutableMessage(message.getId())
                .setKeepUntil(keepUntil)
                .build();
        messages.put(message.getId(), modified);
        dirtyMessages.add(message.getId());
    }

    /**
     * Returns the stream of the messages that are already detected as duplicates.
     */
    Stream<InboxMessage> recentDuplicates() {
        return duplicates.stream();
    }

    /**
     * Writes all the pending changes to the passed {@code InboxStorage}.
     */
    void flushTo(InboxStorage storage) {
        var toWrite = messages.values()
                .stream()
                .filter(message -> dirtyMessages.contains(message.getId()))
                .collect(toList());
        storage.writeBatch(toWrite);
        storage.removeBatch(removals);
        toWrite.clear();
        removals.clear();
        duplicates.clear();
    }

    /**
     * Returns the messages that are marked to be removed.
     */
    @VisibleForTesting
    Iterator<InboxMessage> removals() {
        return removals.iterator();
    }
}
