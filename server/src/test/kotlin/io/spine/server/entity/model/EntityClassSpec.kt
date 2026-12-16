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

package io.spine.server.entity.model

import com.google.common.testing.EqualsTester
import io.spine.server.entity.AbstractEntity
import io.spine.server.given.organizations.Organization
import io.spine.server.given.organizations.OrganizationId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements the Java suite `EntityClassTest` with the spec of equality.
 */
@DisplayName("`EntityClass` should")
internal class EntityClassSpec {

    @Test
    fun `support equality`() {
        EqualsTester()
            .addEqualityGroup(
                EntityClass(TestEntity::class.java),
                EntityClass(TestEntity::class.java)
            )
            .addEqualityGroup(EntityClass(OtherEntity::class.java))
            .testEquals()
    }

    private class TestEntity(id: OrganizationId) :
        AbstractEntity<OrganizationId, Organization>(id)

    private class OtherEntity(id: OrganizationId) :
        AbstractEntity<OrganizationId, Organization>(id)
}
