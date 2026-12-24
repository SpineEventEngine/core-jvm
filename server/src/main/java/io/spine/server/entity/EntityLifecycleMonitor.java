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

package io.spine.server.entity;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Lists;
import io.spine.annotation.Internal;
import io.spine.base.Error;
import io.spine.core.Event;
import io.spine.core.MessageId;
import io.spine.core.Signal;
import io.spine.protobuf.AnyPacker;
import io.spine.validation.NonValidated;
import io.spine.validation.ValidationError;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.util.List;
import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * An implementation of {@link TransactionListener} that monitors the transaction flow and
 * triggers the {@link EntityLifecycle}.
 *
 * <p>On a successful {@link Phase}, memoizes the ID of the applied message. After a successful
 * transaction commit, passes the memoized IDs to the {@link EntityLifecycle} of the entity under
 * transaction, along with the information about the mutations performed under the transaction - an
 * {@link EntityRecordChange}.
 *
 * <p>An instance of this {@link TransactionListener} is meant to serve for a single
 * {@link Transaction}. When trying to reuse a listener for multiple transactions,
 * an {@link IllegalStateException} is thrown.
 *
 * @param <I>
 *         ID type of the entity under transaction
 */
@Internal
public final class EntityLifecycleMonitor<I> implements TransactionListener<I> {

    private final Repository<I, ?> repository;
    private final List<MessageId> acknowledgedMessages;
    private final I entityId;
    private @MonotonicNonNull Signal<?, ?, ?> lastMessage;

    private EntityLifecycleMonitor(Repository<I, ?> repository, I id) {
        this.repository = repository;
        this.acknowledgedMessages = Lists.newArrayList();
        this.entityId = id;
    }

    /**
     * Creates a new instance of {@code EntityLifecycleMonitor}.
     *
     * @param repository
     *         the repository of the entity under transaction
     * @param id
     *         the entity ID
     */
    public static <I> EntityLifecycleMonitor<I> newInstance(Repository<I, ?> repository, I id) {
        checkNotNull(repository);
        checkNotNull(id);
        return new EntityLifecycleMonitor<>(repository, id);
    }

    /**
     * Creates a new instance with a single {@linkplain #acknowledgedMessages acknowledged} message.
     *
     * @param repository
     *         the repository of the entity under transaction
     * @param id
     *         the entity ID
     * @param message
     *         the artificially injected acknowledged message
     */
    static <I> EntityLifecycleMonitor<I>
    withAcknowledgedMessage(Repository<I, ?> repository, I id, Signal<?, ?, ?> message) {
        var monitor = newInstance(repository, id);
        monitor.lastMessage = message;
        monitor.acknowledgedMessages.add(message.messageId());
        return monitor;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Memoizes the dispatched message for diagnostics in case of a failure.
     */
    @Override
    public void onBeforePhase(Phase<I> phase) {
        lastMessage = phase.signal();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Memoizes the ID of the event applied by the given phase. The received event IDs will be
     * reported to the {@link EntityLifecycle} after a successful commit.
     */
    @Override
    public void onAfterPhase(Phase<I> phase) {
        checkSameEntity(phase.entityId());
        var messageId = phase.signal().messageId();
        acknowledgedMessages.add(messageId);
    }

    @Override
    public void onBeforeCommit(@NonValidated EntityRecord entityRecord) {
        // NOP.
    }

    /**
     * {@inheritDoc}
     *
     * <p>Notifies the {@link EntityLifecycle} of the entity state change.
     */
    @Override
    public void onAfterCommit(EntityRecordChange change) {
        Set<MessageId> signalIds = ImmutableSet.copyOf(acknowledgedMessages);
        if (lastMessage != null) {
            // If lastMessage is null, then no messages have been applied, hence no changes
            // performed.
            repository.lifecycleOf(entityId)
                      .onStateChanged(change, signalIds, lastMessage.asMessageOrigin());
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Notifies the {@link EntityLifecycle} of the failure.
     */
    @Override
    public void onTransactionFailed(Error cause, EntityRecord entityRecord) {
        if (!cause.hasDetails()) {
            return;
        }
        var details = AnyPacker.unpack(cause.getDetails());
        if (details instanceof ValidationError error) {
            checkState(lastMessage != null, "Transaction failed but no messages were propagated.");
            var causeMessage = lastMessage.messageId();
            var rootMessage = lastMessage.rootMessage();
            repository.lifecycleOf(entityId)
                      .onInvalidEntity(causeMessage,
                                       rootMessage,
                                       error,
                                       entityRecord.getVersion());
        }
    }

    @Override
    public void onTransactionFailed(Event cause, @NonValidated EntityRecord entityRecord) {
        // NOP.
    }

    /**
     * Ensures that the given entity is the same as was given the previous time.
     *
     * <p>An instance of {@code EntityLifecycleMonitor} should not be reused for multiple entity
     * transactions. Thus, if the given entity is not the same as seen before,
     * an {@link IllegalStateException} is thrown
     *
     * @param entityId
     *         the ID of the entity to check
     * @throws IllegalStateException
     *         if the check fails
     */
    private void checkSameEntity(I entityId) throws IllegalStateException {
        checkState(this.entityId.equals(entityId),
                   "Tried to reuse an instance of %s for multiple transactions.",
                   EntityLifecycleMonitor.class.getSimpleName());
    }
}
