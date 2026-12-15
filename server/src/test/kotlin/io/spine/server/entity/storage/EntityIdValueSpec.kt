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

package io.spine.server.entity.storage

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.base.Identifier
import io.spine.core.tenantId
import io.spine.net.internetDomain
import io.spine.server.type.given.withEarlierPrefix
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The value of the `entity_id` column should")
internal class EntityIdValueSpec {

    @Test
    fun `not depend on the type URL prefix of the packed ID`() {
        val packed = Identifier.pack(tenantId { value = "acme" })

        packed.withEarlierPrefix().toEntityIdValue() shouldBe packed.toEntityIdValue()
    }

    @Test
    fun `tell apart the IDs that have the same value in different fields`() {
        val byDomain = tenantId { domain = internetDomain { value = NAME } }
        val byValue = tenantId { value = NAME }

        entityIdValueOf(byDomain) shouldNotBe entityIdValueOf(byValue)
    }

    @Test
    fun `be the compact JSON of the ID`() {
        entityIdValueOf(tenantId { value = NAME }) shouldBe """{"value":"$NAME"}"""
        entityIdValueOf(NAME) shouldBe """"$NAME""""
        entityIdValueOf(42) shouldBe "42"
    }

    private companion object {
        const val NAME = "example.org"
    }
}
