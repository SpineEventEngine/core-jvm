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

import io.kotest.matchers.shouldBe
import io.spine.client.Targets.allOf
import io.spine.server.bc.given.SecretProjectRepository
import io.spine.server.given.organizations.Organization
import io.spine.server.stand.given.MenuRepository
import io.spine.test.aggregate.event.AggProjectCreated
import io.spine.test.bc.SecretProject
import io.spine.test.stand.Menu
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * [SecretProject] is marked with `(internal_type)`, while [Menu] and [Organization]
 * are not internal.
 */
@DisplayName("`TopicValidator` should")
internal class TopicValidatorSpec {

    private val validator = TopicValidator(
        InMemoryTypeRegistry.newInstance().apply {
            register(MenuRepository())
            register(SecretProjectRepository())
        }
    )

    @Test
    fun `allow subscribing to an exposed state of an entity the 'Stand' serves`() {
        validator.allows(allOf(Menu::class.java)) shouldBe true
    }

    @Test
    fun `not allow subscribing to an internal state of an entity the 'Stand' serves`() {
        validator.allows(allOf(SecretProject::class.java)) shouldBe false
    }

    @Test
    fun `not allow subscribing to a state of an entity the 'Stand' does not serve`() {
        validator.allows(allOf(Organization::class.java)) shouldBe false
    }

    @Test
    fun `allow subscribing to an event`() {
        validator.allows(allOf(AggProjectCreated::class.java)) shouldBe true
    }
}
