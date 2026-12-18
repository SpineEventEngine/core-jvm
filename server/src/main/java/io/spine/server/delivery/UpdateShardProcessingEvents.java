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

package io.spine.server.delivery;

import io.spine.base.EventMessage;
import io.spine.server.delivery.event.ShardProcessingRequested;

import java.util.Optional;

import static io.spine.protobuf.AnyPacker.pack;

/**
 * Updates the {@code ShardProcessingRequested} events residing in the {@code Conveyor} by setting
 * the passed {@link DeliveryRunInfo} into each.
 */
final class UpdateShardProcessingEvents implements ConveyorJob {

    private final DeliveryRunInfo runInfo;

    /**
     * Creates a new job with the passed delivery run info to set into the matching events.
     */
    UpdateShardProcessingEvents(DeliveryRunInfo info) {
        runInfo = info;
    }

    @Override
    public Optional<InboxMessage> modify(InboxMessage message) {
        if (message.hasEvent()) {
            var event = message.getEvent();
            var eventMessage = event.enclosedMessage();
            if (eventMessage instanceof ShardProcessingRequested request) {
                var updatedSignal = updateWithRunInfo(request);
                var modified = inject(updatedSignal, message);
                return Optional.of(modified);
            }
        }
        return Optional.empty();
    }

    /**
     * Injects the passed event message into the copy of the passed {@code InboxMessage}
     * and returns a new {@code InboxMessage} with the modified data.
     *
     * @param what
     *         the event message to inject
     * @param destination
     *         the original inbox message into a copy of which the passed event message should be
     *         injected
     * @return a copy of the passed {@code InboxMessage} with the passed event message injected
     */
    private static InboxMessage inject(EventMessage what, InboxMessage destination) {
        var event = destination.getEvent();
        var modifiedEvent = event.toBuilder()
                .setMessage(pack(what))
                .build();
        var modifiedMessage = destination.toBuilder()
                .setEvent(modifiedEvent)
                .build();
        return modifiedMessage;
    }

    private ShardProcessingRequested updateWithRunInfo(ShardProcessingRequested signal) {
        var modifiedSignal = signal.toBuilder()
                .setRunInfo(runInfo)
                .build();
        return modifiedSignal;
    }
}
