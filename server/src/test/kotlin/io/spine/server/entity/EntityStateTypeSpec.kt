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

package io.spine.server.entity

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.option.EntityOption.Kind.ENTITY
import io.spine.server.given.organizations.Organization
import io.spine.server.given.organizations.OrganizationId
import io.spine.system.server.MemoizingWriteSide
import io.spine.system.server.event.EntityCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The type of an entity state should be identified by its name in")
internal class EntityStateTypeSpec {

    /**
     * The repository under the test.
     *
     * It is declared with the Java supertype, because `storageConverter()` is accessible
     * from this package only through it.
     */
    private val repository: RecordBasedRepository<OrganizationId, TestEntity, Organization> =
        TestRepository()

    @Test
    fun `the model class`() {
        repository.entityModelClass().stateType().name().value() shouldBe ORGANIZATION
    }

    @Test
    fun `the repository`() {
        repository.entityStateType().value() shouldBe ORGANIZATION
    }

    @Test
    fun `the storage converter created by the repository`() {
        repository.storageConverter().entityStateType().value() shouldBe ORGANIZATION
    }

    @Test
    fun `the System events on the lifecycle of the entity`() {
        val writeSide = MemoizingWriteSide.singleTenant()
        val lifecycle = EntityLifecycle.newBuilder()
            .setEntityId(OrganizationId.generate())
            .setEntityType(repository.entityModelClass())
            .setSystemWriteSide(writeSide)
            .build()

        lifecycle.onEntityCreated(ENTITY)

        val created = writeSide.lastSeenEvent()
            .message()
            .shouldBeInstanceOf<EntityCreated>()
        created.entity.typeName shouldBe ORGANIZATION
    }

    private class TestEntity(id: OrganizationId) :
        AbstractEntity<OrganizationId, Organization>(id)

    private class TestRepository :
        AbstractEntityRepository<OrganizationId, TestEntity, Organization>()

    private companion object {

        /**
         * The full name of the [Organization] type.
         *
         * It is a literal, so that the tests do not depend on the code that obtains the name.
         */
        const val ORGANIZATION = "spine.test.server.organizations.Organization"
    }
}
