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

package io.spine.server.type;

import io.spine.base.MessageContext;
import io.spine.base.SignalMessage;
import io.spine.core.ActorContext;
import io.spine.core.MessageId;
import io.spine.core.Origin;
import io.spine.core.Signal;
import io.spine.core.SignalId;
import io.spine.core.TenantId;

/**
 * A common interface for envelopes of signal messages.
 *
 * @param <I> the type of the message ID
 * @param <T> the type of the object that wraps a message
 * @param <C> the type of the message context
 */
public interface SignalEnvelope<I extends SignalId,
                                T extends Signal<I, ?, C>,
                                C extends MessageContext>
        extends MessageEnvelope<I, T, C> {

    /**
     * Obtains ID of the tenant in which context the actor works.
     */
    TenantId tenantId();

    /**
     * Obtains an actor context for the wrapped message.
     */
    default ActorContext actorContext() {
        return outerObject().actorContext();
    }

    /**
     * Obtains the message ID of the signal.
     */
    default MessageId messageId() {
        return outerObject().messageId();
    }

    @Override
    default Origin asMessageOrigin() {
        return outerObject().asMessageOrigin();
    }

    @Override
    SignalMessage message();
}
