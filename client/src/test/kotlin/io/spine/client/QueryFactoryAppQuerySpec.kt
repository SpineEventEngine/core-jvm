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

package io.spine.client

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldStartWith
import io.spine.core.tenantId
import io.spine.protobuf.AnyPacker
import io.spine.test.client.FindTestEntities
import io.spine.test.client.TestEntity
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`QueryFactory`, creating a request to execute an Application Query, should")
internal class QueryFactoryAppQuerySpec {

    private val tenant = tenantId { value = "Tenant of the factory" }
    private val requests = TestActorRequestFactory(javaClass, tenant)
    private val message = FindTestEntities.Query.newBuilder()
        .setNamePrefix("A")
        .build()

    @Test
    fun `pack the given message`() {
        val request = requests.query().appQuery(message)

        AnyPacker.unpack(request.message) shouldBe message
    }

    @Test
    fun `give each request an ID of its own`() {
        val factory = requests.query()

        val first = factory.appQuery(message)
        val second = factory.appQuery(message)

        first.id.value shouldStartWith "query-"
        first.id shouldNotBe second.id
    }

    @Test
    fun `tell the actor and the tenant of the factory`() {
        val request = requests.query().appQuery(message)

        request.context.actor shouldBe requests.actor()
        request.context.tenantId shouldBe tenant
    }

    @Test
    fun `give the request the actor context of the other queries of the factory`() {
        val factory = requests.query()

        factory.appQuery(message).context shouldBe factory.all(TestEntity::class.java).context
    }
}
