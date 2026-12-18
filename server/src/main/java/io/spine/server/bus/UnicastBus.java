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

package io.spine.server.bus;

import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.base.Identifier;
import io.spine.core.Signal;
import io.spine.server.type.MessageEnvelope;
import io.spine.server.type.SignalEnvelope;
import io.spine.type.MessageClass;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A bus that delivers a message to one dispatcher.
 *
 * @param <T>
 *         the type of the delivered signals
 * @param <E>
 *         the type of the envelopes of the delivered signals
 * @param <C>
 *         the message class corresponding to the delivered signal
 * @param <D>
 *         the type of dispatchers which receive the signals
 * @see MulticastBus
 */
@Internal
public abstract class UnicastBus<T extends Signal<?, ?, ?>,
                                 E extends SignalEnvelope<?, T, ?>,
                                 C extends MessageClass<? extends Message>,
                                 D extends MessageDispatcher<C, E>>
        extends Bus<T, E, C, D> {

    protected UnicastBus(BusBuilder<?, T, E, C, D> builder) {
        super(builder);
    }

    protected D dispatcherOf(E envelope) {
        return registry().dispatcherOf(envelope)
                         .orElseThrow(() -> noDispatcherFound(envelope));
    }

    private static IllegalStateException noDispatcherFound(MessageEnvelope<?, ?, ?> envelope) {
        var id = Identifier.toString(envelope.id());
        throw newIllegalStateException(
                "No dispatcher found for the command (class: `%s` id: `%s`).",
                envelope.messageClass(), id
        );
    }
}
