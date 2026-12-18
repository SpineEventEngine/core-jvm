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

import io.kotest.matchers.shouldBe
import io.spine.base.Identifier.newUuid
import io.spine.core.UserId
import io.spine.core.userId
import io.spine.testing.client.TestActorRequestFactory
import io.spine.time.ZoneId
import io.spine.time.ZoneIds.systemDefault
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`TestActorRequestFactory` should")
class TestActorRequestFactorySpec {

    private lateinit var userId: UserId
    private lateinit var zoneId: ZoneId

    @BeforeEach
    fun generateIds() {
        userId = userId{ value = newUuid() }
        zoneId = systemDefault()
    }

    @Test
    fun `accept 'null' for tenant ID in single-tenant context`() {
        val factory = TestActorRequestFactory(null, userId, zoneId)
        factory.tenantId() shouldBe null
    }

    @Test
    fun `assume 'systemDefault()' time zone if created using class name`() {
        val factory = TestActorRequestFactory(javaClass)
        factory.zoneId() shouldBe systemDefault()
    }
}
