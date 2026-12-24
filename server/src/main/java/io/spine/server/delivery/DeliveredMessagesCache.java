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

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.protobuf.Timestamp;
import io.spine.base.Time;

import java.util.Set;

/**
 * A cache of the messages locally delivered within the instance of {@link Delivery}.
 *
 * <p>The cache is limited in size, aiming to hunt down only the duplicates of the recently
 * delivered messages. The idea behind it is that the messages were read locally anyway,
 * so their identifiers may as well be reused for deduplication instead of just wasting
 * the effort and feeding the garbage collector.
 */
final class DeliveredMessagesCache {

    private final Cache<DispatchingId, Timestamp> cache =
            CacheBuilder.newBuilder()
                        .maximumSize(1_000)
                        .build();

    /**
     * Returns the set of the identifiers of the delivered messages.
     */
    Set<DispatchingId> allDelivered() {
        return cache.asMap()
                    .keySet();
    }

    /**
     * Records the delivery of the message.
     */
    void recordDelivered(InboxMessage message) {
        var id = new DispatchingId(message);
        cache.put(id, Time.currentTime());
    }
}
