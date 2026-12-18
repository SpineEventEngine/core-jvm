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

package io.spine.client;

import com.google.protobuf.Message;
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.base.MessageContext;
import io.spine.core.EmptyContext;
import io.spine.core.EventContext;

import java.util.function.Consumer;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Adapts a consumer of an event message to the {@link EventConsumer} interface.
 *
 * @param <M>
 *         the type of {@code Messages} which are consumed
 * @param <C>
 *         the type of message context for the consumed messages
 */
abstract class DelegatingConsumer<M extends Message, C extends MessageContext>
        implements MessageConsumer<M, C> {

    private final Consumer<M> delegate;

    static <E extends EventMessage> EventConsumer<E> ofEvent(Consumer<E> consumer) {
        checkNotNull(consumer);
        return new DelegatingEventConsumer<>(consumer);
    }

    static <S extends EntityState<?>> StateConsumer<S> ofState(Consumer<S> consumer) {
        checkNotNull(consumer);
        return new DelegatingStateConsumer<>(consumer);
    }

    private DelegatingConsumer(Consumer<M> delegate) {
        this.delegate = checkNotNull(delegate);
    }

    /**
     * Obtains the reference to the consumer of a message, which will be used for
     * diagnostic purposes.
     *
     * <p>If the passed instance is a {@code DelegatingConsumer}, its delegate will be returned.
     * Otherwise, the method returns the passed instance.
     */
    static Object toRealConsumer(MessageConsumer<?, ?> consumer) {
        return consumer instanceof DelegatingConsumer
               ? ((DelegatingConsumer<?, ?>) consumer).delegate()
               : consumer;
    }

    /** Obtains the consumer of the event message to which this consumer delegates. */
    private Consumer<M> delegate() {
        return delegate;
    }

    /** Passes the event message to the associated consumer. */
    @Override
    public void accept(M m, C context) {
        delegate.accept(m);
    }

    /**
     * Adapts a consumer of an event message to the {@link EventConsumer} interface.
     *
     * @param <E>
     *         the type of consumed events
     */
    private static final class DelegatingEventConsumer<E extends EventMessage>
            extends DelegatingConsumer<E, EventContext>
            implements EventConsumer<E> {

        private DelegatingEventConsumer(Consumer<E> delegate) {
            super(delegate);
        }
    }

    /**
     * Adapts a {@code Consumer} of an {@code EntityState} to the {@link StateConsumer} interface.
     *
     * @param <S>
     *         the type of consumed {@code Entity} states
     */
    private static final class DelegatingStateConsumer<S extends EntityState<?>>
            extends DelegatingConsumer<S, EmptyContext>
            implements StateConsumer<S> {

        private DelegatingStateConsumer(Consumer<S> delegate) {
            super(delegate);
        }

        @Override
        public void accept(S s) {
            accept(s, EmptyContext.getDefaultInstance());
        }
    }
}
