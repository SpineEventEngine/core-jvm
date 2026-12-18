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

package io.spine.server.event;

import io.spine.annotation.Internal;
import io.spine.base.Time;
import io.spine.core.ActorContext;
import io.spine.core.EventContext;
import io.spine.core.Origin;
import io.spine.server.type.MessageEnvelope;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Origin of an event.
 *
 * <p>An event may originate from:
 * <ol>
 *     <li>another signal, a command or an event;
 *     <li>an actor in the case of an import.
 * </ol>
 */
@Internal
public final class EventOrigin {

    private final @Nullable Origin otherMessage;
    private final @Nullable ActorContext importOrigin;

    private EventOrigin(@Nullable Origin otherMessage,
                        @Nullable ActorContext importOrigin) {
        this.otherMessage = otherMessage;
        this.importOrigin = importOrigin;
    }

    /**
     * Creates an {@code EventOrigin} from the given message.
     *
     * @param envelope
     *         the parent message
     */
    public static EventOrigin fromAnotherMessage(MessageEnvelope<?, ?, ?> envelope) {
        checkNotNull(envelope);
        var origin = envelope.asMessageOrigin();
        return new EventOrigin(origin, null);
    }

    /**
     * Creates an {@code EventOrigin} from a pre-assembled {@link Origin}.
     */
    public static EventOrigin from(Origin origin) {
        checkNotNull(origin);
        return new EventOrigin(origin, null);
    }

    /**
     * Creates an {@code EventOrigin} for the case of an event import.
     *
     * @param actor
     *         the context the actor importing the event
     */
    public static EventOrigin forImport(ActorContext actor) {
        checkNotNull(actor);
        return new EventOrigin(null, actor);
    }

    /**
     * Creates a new {@link EventContext.Builder} with this origin.
     *
     * <p>For a parent message origin, the {@code past_message} attribute is populated.
     *
     * <p>For an import origin, the {@code import_context} attribute is populated.
     *
     * @return new {@code EventContext} builder
     */
    EventContext.Builder contextBuilder() {
        var builder = EventContext.newBuilder();
        if (otherMessage != null) {
            builder.setPastMessage(otherMessage)
                   .setTimestamp(Time.currentTime());
        } else if (importOrigin != null) {
            builder.setImportContext(importOrigin)
                   .setTimestamp(importOrigin.getTimestamp());
        } else {
            throw new IllegalStateException("Event origin is undefined.");
        }
        return builder;
    }
}
