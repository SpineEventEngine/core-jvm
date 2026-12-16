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

package io.spine.server.delivery

import io.kotest.matchers.shouldBe
import io.spine.test.delivery.DCounter
import io.spine.test.delivery.numberAdded
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests the shards that [UniformAcrossAllShards] chooses.
 *
 * The inboxes hold messages stored by the earlier versions of the framework. An entity must
 * stay in the same shard, so the expected values are literals.
 */
@DisplayName("`UniformAcrossAllShards` should keep the shard of an entity with")
internal class UniformAcrossAllShardsSpec {

    @Test
    fun `a 'String' ID`() {
        listOf("first", "second", "third").map(::indexOf) shouldBe listOf(36, 95, 1)
    }

    @Test
    fun `a numeric ID`() {
        listOf(1, 42L).map(::indexOf) shouldBe listOf(57, 82)
    }

    @Test
    fun `a message ID`() {
        indexOf(numberAdded { calculatorId = "first" }) shouldBe 69
    }

    private fun indexOf(entityId: Any): Int {
        val strategy = UniformAcrossAllShards.forNumber(100)
        val index = strategy.determineIndex(entityId, TypeName.of(DCounter::class.java))
        index.ofTotal shouldBe 100
        return index.index
    }
}
