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

import io.spine.core.BoundedContextName;
import io.spine.server.transport.ChannelId;
import io.spine.type.TypeName;

import java.util.function.Consumer;

import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.server.transport.MessageChannel.channelIdFor;

/**
 * Sends and receives the {@link BoundedContextOnline} statuses.
 */
final class StatusExchange extends SingleChannelExchange {

    private static final Class<BoundedContextOnline> TYPE = BoundedContextOnline.class;

    /**
     * The ID of the channel used to exchange {@code BoundedContextOnline} messages.
     */
    private static final ChannelId CHANNEL = channelIdFor(TypeName.of(TYPE));

    /**
     * Creates a new exchange over the passed transport link.
     */
    StatusExchange(TransportLink link) {
        super(link);
    }

    @Override
    ChannelId channel() {
        return CHANNEL;
    }

    /**
     * Tells other Bounded Contexts that this context is now connected to the transport
     * and available for communication.
     */
    void declareOnlineStatus() {
        var notification = BoundedContextOnline.newBuilder()
                .setContext(context())
                .build();
        var message = ExternalMessages.of(notification);
        publisher().publish(message.getId(), message);
    }

    /**
     * Reacts upon {@link BoundedContextOnline} message by calling the passed {@code callback}.
     */
    void onBoundedContextOnline(Consumer<BoundedContextOnline> callback) {
        subscriber().addObserver(new Observer(context(), callback));
    }

    /**
     * Triggers the specified callback upon each received {@code BoundedContextOnline} message.
     */
    private static final class Observer extends AbstractChannelObserver {

        private final Consumer<BoundedContextOnline> callback;

        private Observer(BoundedContextName context, Consumer<BoundedContextOnline> callback) {
            super(context, TYPE);
            this.callback = callback;
        }

        @Override
        protected void handle(ExternalMessage message) {
            var msg = asOriginal(message);
            callback.accept(msg);
        }

        private static BoundedContextOnline asOriginal(ExternalMessage message) {
            var msg = unpack(message.getOriginalMessage(), TYPE);
            return msg;
        }
    }
}
