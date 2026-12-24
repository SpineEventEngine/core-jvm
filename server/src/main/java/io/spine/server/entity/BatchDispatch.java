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
import io.spine.core.MessageId;
import io.spine.server.dispatch.BatchDispatchOutcome;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.dispatch.Interruption;
import io.spine.server.type.EventEnvelope;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A process of propagation of a number of events.
 */
final class BatchDispatch {

    private final EventPlayingTransaction<?, ?, ?, ?> transaction;

    private final BatchDispatchOutcome.Builder propagation = BatchDispatchOutcome.newBuilder();
    private boolean successful = true;
    private MessageId lastMessage = MessageId.getDefaultInstance();

    BatchDispatch(EventPlayingTransaction<?, ?, ?, ?> transaction) {
        this.transaction = checkNotNull(transaction);
        propagation.setTargetEntity(transaction.entityId());
    }

    /**
     * Propagates the given event and memorizes the propagation result.
     */
    void play(Event event) {
        if (successful) {
            var eventEnvelope = EventEnvelope.of(event);
            var outcome = transaction.play(eventEnvelope);
            propagation.addOutcome(outcome);
            successful = !outcome.hasError();
            lastMessage = event.messageId();
        } else {
            var interruption = Interruption.newBuilder()
                    .setStoppedAt(lastMessage)
                    .buildPartial();
            var outcome = DispatchOutcome.newBuilder()
                    .setPropagatedSignal(event.messageId())
                    .setInterrupted(interruption)
                    .build();
            propagation.addOutcome(outcome);
        }
    }

    /**
     * Obtains the summary of all the propagated events.
     */
    BatchDispatchOutcome summary() {
        return propagation
                .setSuccessful(successful)
                .build();
    }
}
