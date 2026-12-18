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

import io.spine.annotation.Internal;
import io.spine.core.Event;
import io.spine.server.dispatch.BatchDispatchOutcome;
import io.spine.server.dispatch.DispatchOutcome;

import java.util.Collection;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Collections.singleton;

/**
 * Plays events upon a certain entity.
 */
@Internal
public interface EventPlayer {

    /**
     * Plays the given events against the underlying entity.
     *
     * <p>Typically, the entity state is changed during this operation.
     *
     * @param events
     *         the event stream to play
     */
    BatchDispatchOutcome play(Iterable<Event> events);

    /**
     * Plays the given event.
     *
     * <p>This is a convenience method. See {@link #play(Iterable)} for more info.
     *
     * @param event
     *         the event to play
     */
    default DispatchOutcome play(Event event) {
        Collection<Event> events = singleton(event);
        var batchDispatchOutcome = play(events);
        var outcome = batchDispatchOutcome.getOutcomeList().get(0);
        return outcome;
    }

    /**
     * Creates a transactional {@code EventPlayer} for the given
     * {@linkplain TransactionalEntity entity}.
     *
     * <p>It is expected that the given entity is currently in a transaction.
     * If this condition is not met, an {@code IllegalStateException} is
     * {@linkplain TransactionalEntity#tx() thrown}.
     *
     * @param entity
     *         the entity for which to create the player
     * @return new instance of {@code EventPlayer}
     * @throws IllegalStateException
     *         if the given entity is not currently in transaction
     * @throws IllegalArgumentException
     *         if the entity transaction does not support event playing
     */
    static EventPlayer forTransactionOf(TransactionalEntity<?, ?, ?> entity) {
        checkNotNull(entity);
        Transaction<?, ?, ?, ?> tx = entity.tx();
        checkArgument(tx instanceof EventPlayingTransaction,
                      "`EventPlayer` can only be created for the entity " +
                              "whose transaction type is `EventPlayingTransaction`.");
        EventPlayingTransaction<?, ?, ?, ?> cast = (EventPlayingTransaction<?, ?, ?, ?>) tx;
        return new TransactionalEventPlayer(cast);
    }
}
