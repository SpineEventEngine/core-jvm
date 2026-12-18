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

import io.spine.core.Ack;
import io.spine.core.Signal;
import io.spine.server.type.MessageEnvelope;
import io.spine.server.type.SignalEnvelope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.google.common.truth.Truth.assertThat;

/**
 * The abstract test suite for the tests of the builders of buses.
 *
 * @see io.spine.server.commandbus.CommandBusBuilderTest
 * @see io.spine.server.event.EventBusBuilderTest
 */
public abstract class BusBuilderTest<B extends BusBuilder<?, T, E, ?, ?>,
                                     E extends SignalEnvelope<?, T, ?>,
                                     T extends Signal<?, ?, ?>> {

    protected abstract B builder();

    @Test
    @DisplayName("allow adding filter")
    void allowAddingFilter() {
        BusFilter<E> filter = new StubFilter<>();

        assertThat(builder().appendFilter(filter)
                            .filters())
                .contains(filter);
    }

    @SuppressWarnings("CheckReturnValue") // calling builder
    @Test
    @DisplayName("preserve filters order")
    void preserveFiltersOrder() {
        BusFilter<E> first = new StubFilter<>();
        BusFilter<E> second = new StubFilter<>();

        var builder = builder();
        builder.appendFilter(first)
               .appendFilter(second);
        var filters = builder.filters();

        assertThat(filters)
                .containsExactly(first, second);
    }

    @Test
    @DisplayName("add listener")
    void addingListener() {
        Listener<E> listener = (e) -> {};

        assertThat(builder().addListener(listener)
                            .listeners())
                .contains(listener);
    }

    @Test
    @DisplayName("remove listener")
    void removingListener() {
        Listener<E> listener = (e) -> {};

        assertThat(builder().addListener(listener)
                            .removeListener(listener)
                            .listeners())
                .doesNotContain(listener);
    }

    /**
     * Stub implementation of {@code BusFilter} that always returns empty {@code Optional}.
     */
    private static final class StubFilter<E extends MessageEnvelope<?, ?, ?>>
            implements BusFilter<E> {

        @Override
        public Optional<Ack> filter(E envelope) {
            return letPass();
        }
    }
}
