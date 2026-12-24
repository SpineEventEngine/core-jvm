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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`UniformAcrossAllShards` should")
class UniformStrategyTest {

    @Test
    @DisplayName("return single shard strategy")
    void singleShard() {
        var strategy = UniformAcrossAllShards.singleShard();
        assertThat(strategy.shardCount())
                .isEqualTo(1);
    }

    @Test
    @DisplayName("allow to create a strategy with the given number of shards")
    void customShardNumber() {
        var shards = 42;
        var strategy = UniformAcrossAllShards.forNumber(shards);
        assertThat(strategy.shardCount())
                .isEqualTo(shards);
    }

    @Test
    @DisplayName("not accept a negative shard number")
    void negativeNumberOfShards() {
        assertThrows(IllegalArgumentException.class,
                     () -> UniformAcrossAllShards.forNumber(-7));
    }

    @Test
    @DisplayName("not accept a zero number of shards")
    void zeroShards() {
        assertThrows(IllegalArgumentException.class,
                     () -> UniformAcrossAllShards.forNumber(0));
    }
}
