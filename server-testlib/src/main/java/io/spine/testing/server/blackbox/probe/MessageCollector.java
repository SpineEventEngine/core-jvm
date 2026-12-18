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

package io.spine.testing.server.blackbox.probe;

import com.google.common.collect.ImmutableList;
import com.google.common.truth.extensions.proto.ProtoTruth;
import com.google.protobuf.Message;
import io.spine.core.Signal;
import io.spine.core.SignalId;
import io.spine.core.TenantId;
import io.spine.server.bus.Listener;
import io.spine.server.type.MessageEnvelope;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;
import static java.util.Collections.synchronizedList;
import static java.util.Collections.synchronizedMap;
import static java.util.Optional.ofNullable;

/**
 * Abstract base for message listeners that collect messages posted to a bus.
 *
 * @param <I>
 *         the type of the signal identifiers
 * @param <T>
 *         the type of the collected signals
 * @param <E>
 *         the type of the message envelopes
 */
abstract class MessageCollector<I extends SignalId,
                                T extends Signal<I, ?, ?>,
                                E extends MessageEnvelope<I, T, ?>>
        implements Listener<E> {

    private final List<T> outerObjects = synchronizedList(new ArrayList<>());
    private final Map<I, Message> messages = synchronizedMap(new HashMap<>());

    /**
     * Looks up a message by its signal identifier.
     *
     * <p>Searches for a message of type {@code M} that matches the given identifier of type
     * {@code I}. The message is extracted from the envelope of type {@code E}.
     *
     * @param messageId
     *         the identifier of the signal to look up
     * @param messageClass
     *         the expected class of the message
     * @param <M>
     *         the type of the message to return
     * @return an optional containing the message if found, or empty if not found
     */
    public final <M extends Message> Optional<M> find(I messageId, Class<M> messageClass) {
        var commandMessage = messages.get(messageId);
        ProtoTruth.assertThat(commandMessage)
                  .isInstanceOf(messageClass);
        @SuppressWarnings("unchecked") // Checked with an assertion.
        var result = (M) commandMessage;
        return ofNullable(result);
    }

    /**
     * Remembers the passed message envelope and accepts it.
     *
     * <p>Extracts the message and its identifier from the envelope of type {@code E},
     * and stores both the outer object of type {@code T} and the message.
     *
     * @param envelope
     *         the message envelope to accept and store
     */
    @Override
    public final void accept(E envelope) {
        messages.put(envelope.id(), envelope.message());
        outerObjects.add(envelope.outerObject());
    }

    /**
     * Obtains an immutable list with outer objects of messages collected so far.
     *
     * @return all collected outer objects of type {@code T}
     */
    public final ImmutableList<T> all() {
        return ImmutableList.copyOf(outerObjects);
    }

    /**
     * Obtains an immutable list with outer objects of messages belonging to the passed tenant.
     *
     * @param tenantId
     *         the tenant ID to filter by
     * @return outer objects of type {@code T} that belong to the specified tenant
     */
    public final ImmutableList<T> ofTenant(TenantId tenantId) {
        checkNotNull(tenantId);
        var result = outerObjects.stream()
                .filter(m -> tenantId.equals(m.tenant()))
                .collect(toImmutableList());
        return result;
    }
}
