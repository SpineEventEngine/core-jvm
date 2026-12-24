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

import com.google.common.collect.Multimap;
import com.google.common.collect.MultimapBuilder;
import io.spine.core.SignalId;
import io.spine.server.bus.MulticastDispatchListener;
import io.spine.server.tenant.TenantAwareRunner;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import static com.google.common.collect.Multimaps.synchronizedListMultimap;
import static java.util.Collections.synchronizedSet;

/**
 * Listens to the signals dispatched via the {@code MulticastBus}es and notifies the shard
 * observers of a new {@code InboxMessage} only when it has been dispatched to all of
 * its multicast targets.
 */
final class DeliveryDispatchListener implements MulticastDispatchListener {

    private final Multimap<SignalId, InboxMessage> pending =
            synchronizedListMultimap(MultimapBuilder.hashKeys()
                                                    .arrayListValues()
                                                    .build());

    private final Set<SignalId> currentlyDispatching = synchronizedSet(new HashSet<>());

    private final Consumer<InboxMessage> onNewMessage;

    DeliveryDispatchListener(Consumer<InboxMessage> message) {
        onNewMessage = message;
    }

    @Override
    public void onStarted(SignalId signal) {
        currentlyDispatching.add(signal);
    }

    @Override
    public void onCompleted(SignalId signal) {
        var removed = currentlyDispatching.remove(signal);
        if (removed) {
            var messages = pending.removeAll(signal);
            for (var message : messages) {
                propagateMessage(message);
            }
        }
    }

    /**
     * Notifies the subscribed parties of a new message if it is not currently being dispatched.
     *
     * @param message
     *         the message to notify of
     */
    void notifyOf(InboxMessage message) {
        SignalId id = message.hasEvent()
                      ? message.getEvent()
                               .getId()
                      : message.getCommand()
                               .getId();
        if (currentlyDispatching.contains(id)) {
            pending.put(id, message);
        } else {
            propagateMessage(message);
        }
    }

    private void propagateMessage(InboxMessage message) {
        var tenant = message.hasEvent()
                     ? message.getEvent().tenant()
                     : message.getCommand().tenant();
        TenantAwareRunner
                .with(tenant)
                .run(() -> onNewMessage.accept(message));
    }
}
