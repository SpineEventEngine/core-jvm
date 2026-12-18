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

import io.spine.core.Event;
import io.spine.server.dispatch.BatchDispatchOutcome;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * An {@link EventPlayer} that plays events upon the given {@link Transaction}.
 */
final class TransactionalEventPlayer implements EventPlayer {

    private final EventPlayingTransaction<?, ?, ?, ?> transaction;

    /**
     * Creates a new instance of {@code TransactionalEventPlayer}.
     *
     * @param transaction the transaction
     */
    TransactionalEventPlayer(EventPlayingTransaction<?, ?, ?, ?> transaction) {
        this.transaction = checkNotNull(transaction);
    }

    /**
     * Plays the given events upon the underlying entity transaction.
     */
    @Override
    public BatchDispatchOutcome play(Iterable<Event> events) {
        checkNotNull(events);
        var process = new BatchDispatch(transaction);
        for (var event : events) {
            process.play(event);
        }
        return process.summary();
    }
}
