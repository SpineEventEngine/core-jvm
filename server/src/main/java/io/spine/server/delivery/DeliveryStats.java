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

/**
 * The statistics on {@linkplain Delivery#deliverMessagesFrom(ShardIndex) delivering the messages}
 * from a certain shard.
 */
public final class DeliveryStats {

    private final ShardIndex index;
    private final int deliveredCount;

    DeliveryStats(ShardIndex index, int deliveredCount) {
        this.index = index;
        this.deliveredCount = deliveredCount;
    }

    /**
     * Returns the index of the shard for which this statistics is calculated.
     */
    public ShardIndex shardIndex() {
        return index;
    }

    /**
     * Returns the total number of messages delivered.
     */
    public int deliveredCount() {
        return deliveredCount;
    }
}
