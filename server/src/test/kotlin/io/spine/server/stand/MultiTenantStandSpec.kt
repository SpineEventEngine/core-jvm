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

package io.spine.server.stand

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.spine.base.EntityState
import io.spine.client.ActorRequestFactory
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.Given.CustomerAggregate
import io.spine.server.Given.CustomerAggregateRepository
import io.spine.server.entity.given.Given.aggregateOfClass
import io.spine.server.stand.given.StandTestEnv.MemoizeSubscriptionCallback
import io.spine.server.stand.given.StandTestEnv.createRequestFactory
import io.spine.server.stand.given.StandTestEnv.einCustomer
import io.spine.server.stand.given.StandTestEnv.newContext
import io.spine.server.stand.given.StandTestEnv.subscribeAndActivate
import io.spine.test.commandservice.customer.Customer
import io.spine.testing.core.given.GivenTenantId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Runs the cases of [StandSpec] for a multi-tenant [Stand], and checks that
 * the `Stand` keeps the tenants apart.
 */
@DisplayName("Multi-tenant `Stand` should")
internal class MultiTenantStandSpec : StandSpec() {

    @BeforeEach
    override fun setUp() {
        super.setUp()
        val tenantId = GivenTenantId.generate()
        setCurrentTenant(tenantId)
        isMultiTenant = true
        requestFactory = createRequestFactory(tenantId)
    }

    @AfterEach
    fun tearDown() {
        clearCurrentTenant()
    }

    @Test
    fun `not trigger updates of aggregate records for another tenant subscriptions`() {
        val repository = CustomerAggregateRepository()
        val stand = closeAfterTest(newContext(isMultiTenant, repository)).stand()

        // --- Default Tenant
        val defaultTenantCallback = subscribeToAllOf(stand, requestFactory, Customer::class.java)

        // --- Another Tenant
        val anotherFactory = createRequestFactory(GivenTenantId.generate())
        val anotherCallback = subscribeToAllOf(stand, anotherFactory, Customer::class.java)

        // Trigger updates in Default Tenant.
        val customer = einCustomer()
        val customerId = customer.id
        val entity = aggregateOfClass(CustomerAggregate::class.java)
            .withId(customerId)
            .withState(customer)
            .withVersion(1)
            .build()
        stand.post(entity, repository.lifecycleOf(customerId))

        // Verify that Default Tenant callback has got the update.
        defaultTenantCallback.newEntityState() shouldBe pack(customer)

        // And Another Tenant callback has not been called.
        anotherCallback.newEntityState().shouldBeNull()
    }

    private fun subscribeToAllOf(
        stand: Stand,
        factory: ActorRequestFactory,
        stateClass: Class<out EntityState<*>>
    ): MemoizeSubscriptionCallback {
        val allOfType = factory.topic().allOf(stateClass)
        val callback = MemoizeSubscriptionCallback()
        subscribeAndActivate(stand, allOfType, callback)
        callback.newEntityState().shouldBeNull()
        return callback
    }
}
