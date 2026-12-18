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

import io.spine.annotation.VisibleForTesting;
import io.spine.server.type.SignalEnvelope;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Collections.synchronizedSet;

/**
 * Manages consumption of a message posted to the bus by its listeners.
 *
 * @param <E> the type of the {@link SignalEnvelope} posted by the bus
 */
final class Listeners<E extends SignalEnvelope<?, ?, ?>> implements Consumer<E> {

    private final Set<Listener<E>> listeners = synchronizedSet(new HashSet<>());

    Listeners(BusBuilder<?, ?, E, ?, ?> builder) {
        checkNotNull(builder);
        listeners.addAll(builder.listeners());
    }

    void add(Listener<E> listener) {
        checkNotNull(listener);
        listeners.add(listener);
    }

    void remove(Listener<E> listener) {
        checkNotNull(listener);
        listeners.remove(listener);
    }

    @Override
    public void accept(E envelope) {
        listeners.forEach(listener -> {
            try {
                listener.accept(envelope);
            } catch (RuntimeException ignored) {
                // Do nothing.
            }
        });
    }

    @VisibleForTesting
    boolean contains(Listener<E> listener) {
        return listeners.contains(listener);
    }
}
