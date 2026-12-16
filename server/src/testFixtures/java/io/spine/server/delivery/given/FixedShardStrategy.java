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

package io.spine.server.delivery.given;

import io.spine.server.delivery.DeliveryStrategy;
import io.spine.server.delivery.ShardIndex;
import io.spine.type.TypeName;

import java.io.Serializable;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * A delivery strategy that always deliver all the items to the first shard.
 */
public class FixedShardStrategy extends DeliveryStrategy implements Serializable {

    private static final long serialVersionUID = 0;

    private final int shardCount;
    private final ShardIndex nonEmptyShard;

    /**
     * Creates a strategy with the specified number of shards.
     *
     * @param shardCount
     *         the number of shards
     */
    public FixedShardStrategy(int shardCount) {
        checkArgument(shardCount > 0);
        this.shardCount = shardCount;
        nonEmptyShard = ShardIndex
                .newBuilder()
                .setIndex(0)
                .setOfTotal(this.shardCount)
                .build();
    }

    @Override
    public ShardIndex indexFor(Object entityId, TypeName entityStateType) {
        return nonEmptyShard;
    }

    public ShardIndex nonEmptyShard() {
        return nonEmptyShard;
    }

    @Override
    public int shardCount() {
        return shardCount;
    }
}
