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

import io.spine.server.type.EventEnvelope;

/**
 * The part of {@link Inbox} responsible for processing incoming
 * {@link io.spine.server.type.EventEnvelope events}.
 *
 * @param <I>
 *         the type of identifier of inbox target entities
 */
final class InboxOfEvents<I> extends InboxPart<I, EventEnvelope> {

    InboxOfEvents(Inbox.Builder<I> builder) {
        super(builder, builder.eventEndpoints());
    }

    @Override
    protected void setRecordPayload(EventEnvelope envelope, InboxMessage.Builder builder) {
        var event = envelope.outerObject();
        builder.setEvent(event);
    }

    @Override
    protected String extractUuidFrom(EventEnvelope envelope) {
        return envelope.id()
                       .getValue();
    }

    @Override
    protected EventEnvelope asEnvelope(InboxMessage message) {
        return EventEnvelope.of(message.getEvent());
    }

    @Override
    protected InboxMessageStatus determineStatus(EventEnvelope message, InboxLabel label) {
        if (label == InboxLabel.CATCH_UP) {
            return InboxMessageStatus.TO_CATCH_UP;
        }
        return super.determineStatus(message, label);
    }
}
