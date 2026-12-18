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

import io.grpc.stub.StreamObserver;
import io.spine.base.EventMessage;
import io.spine.core.Event;
import io.spine.core.EventContext;

/**
 * A collection of event consumers that delivers messages to them.
 *
 * @param <E>
 *         the type of event messages
 */
final class EventConsumers<E extends EventMessage> extends Consumers<E, EventContext, Event> {

    static <E extends EventMessage> Builder<E> newBuilder() {
        return new Builder<>();
    }

    private EventConsumers(Builder<E> builder) {
        super(builder);
    }

    @Override
    StreamObserver<Event> toObserver() {
        return new DeliveringEventObserver();
    }

    /**
     * The observer to be supplied to gRPC API.
     */
    private final class DeliveringEventObserver extends DeliveringObserver {

        @SuppressWarnings("unchecked") // The correct type is provided by subscription impl.
        @Override
        E toMessage(Event event) {
            return (E) event.enclosedMessage();
        }

        @Override
        EventContext toContext(Event event) {
            return event.context();
        }
    }

    /**
     * The builder for consumers of events.
     *
     * @param <E>
     *         the type of event messages
     */
    static final class Builder<E extends EventMessage>
        extends Consumers.Builder<E, EventContext, Event, Builder<E>> {

        @Override
        Builder<E> self() {
            return this;
        }

        @Override
        EventConsumers<E> build() {
            return new EventConsumers<>(this);
        }
    }
}
