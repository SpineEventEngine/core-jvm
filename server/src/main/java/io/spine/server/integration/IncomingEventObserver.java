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

package io.spine.server.integration;

import com.google.protobuf.Message;
import io.spine.core.BoundedContextName;
import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;
import io.spine.server.tenant.TenantAwareRunner;

import static io.spine.grpc.StreamObservers.noOpObserver;

/**
 * An observer of the incoming {@code external} domain events of one channel.
 *
 * <p>Responsible for receiving those from the transport and dispatching to the local event bus.
 *
 * <p>The channel is named after a message type. It carries either the events of
 * an event type, or the updates of an entity state type.
 */
final class IncomingEventObserver extends AbstractChannelObserver {

    private final BusAdapter bus;

    /**
     * Creates a new observer.
     *
     * @param context
     *         the name of the Bounded Context which receives the events
     * @param channelType
     *         the type that names the observed channel: an event type, or
     *         an entity state type
     * @param bus
     *         the adapter over the event bus to which the observed events should be dispatched
     */
    IncomingEventObserver(BoundedContextName context,
                          Class<? extends Message> channelType,
                          BusAdapter bus) {
        super(context, channelType);
        this.bus = bus;
    }

    @Override
    protected void handle(ExternalMessage message) {
        var event = AnyPacker.unpack(message.getOriginalMessage(), Event.class);
        TenantAwareRunner.with(event.tenant())
                         .run(() -> bus.dispatch(event, noOpObserver()));
    }
}
