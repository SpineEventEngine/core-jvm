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

import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.Message;
import io.spine.type.TypeName;

import java.io.Serial;
import java.io.Serializable;
import java.nio.charset.Charset;

import static com.google.common.base.Preconditions.checkArgument;
import static java.lang.Math.abs;

/**
 * The strategy of splitting the entities into a number of shards uniformly.
 *
 * <p>Uses a hash code of the entity identifier and the remainder of its division by the total
 * number of shards to determine the index of a shard, at which the modification is allowed.
 * To reach the consistency of the hash code values across JVMs,
 * the {@linkplain Hashing#murmur3_32_fixed() MurmurHash3, x86 variant} is used.
 */
@Immutable
public final class UniformAcrossAllShards extends DeliveryStrategy implements Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * The hash function to use for the shard index calculation.
     */
    private static final HashFunction HASHER = Hashing.murmur3_32_fixed();

    private final int numberOfShards;

    /**
     * Creates an instance of this strategy.
     *
     * @param numberOfShards
     *         a number of shards; must be greater than zero
     */
    private UniformAcrossAllShards(int numberOfShards) {
        super();
        checkArgument(numberOfShards > 0, "Number of shards must be positive");
        this.numberOfShards = numberOfShards;
    }

    /**
     * Creates a strategy of uniform target distribution across shards, for a given shard number.
     *
     * @param totalShards
     *         a number of shards
     * @return a uniform distribution strategy instance for a given shard number
     */
    public static DeliveryStrategy forNumber(int totalShards) {
        var result = new UniformAcrossAllShards(totalShards);
        return result;
    }

    @Override
    public ShardIndex indexFor(Object entityId, TypeName entityStateType) {
        if (1 == numberOfShards) {
            return newIndex(0);
        }
        var hashValue = hash(entityId);
        var totalShards = shardCount();
        var indexValue = abs(hashValue % totalShards);
        var result = newIndex(indexValue);
        return result;
    }

    private static int hash(Object entityId) {
        byte[] bytes;
        if (entityId instanceof Message message) {
            bytes = message.toByteArray();
        } else {
            bytes = entityId.toString()
                            .getBytes(Charset.defaultCharset());
        }
        var value = HASHER.hashBytes(bytes)
                          .asInt();
        return value;
    }

    @Override
    public int shardCount() {
        return numberOfShards;
    }

    private ShardIndex newIndex(int indexValue) {
        return newIndex(indexValue, shardCount());
    }

    private enum SingleShard {
        INSTANCE;
        private final UniformAcrossAllShards strategy = new UniformAcrossAllShards(1);
    }

    /**
     * Returns a pre-defined strategy instance, which defines a single shard and puts all
     * the targets into it.
     *
     * @return a strategy that puts all entities in a single shard
     */
    public static DeliveryStrategy singleShard() {
        return SingleShard.INSTANCE.strategy;
    }
}
