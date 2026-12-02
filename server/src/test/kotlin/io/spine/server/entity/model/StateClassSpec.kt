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

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import io.spine.server.given.organizations.Organization
import io.spine.system.server.event.EntityStateChanged
import io.spine.test.bc.SecretProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * [SecretProject] is marked with `(internal_type)`, and [Organization] is not internal.
 */
@DisplayName("`StateClass` should")
internal class StateClassSpec {

    @Test
    fun `tell an internal entity state`() {
        assertSoftly {
            StateClass.isInternalState(SecretProject::class.java) shouldBe true
            StateClass.isExposedState(SecretProject::class.java) shouldBe false
        }
    }

    @Test
    fun `tell an exposed entity state`() {
        assertSoftly {
            StateClass.isInternalState(Organization::class.java) shouldBe false
            StateClass.isExposedState(Organization::class.java) shouldBe true
        }
    }

    @Test
    fun `take no other message for an entity state, even an internal one`() {
        // `EntityStateChanged` is internal through `(internal_all)` of its file.
        assertSoftly {
            StateClass.isInternalState(EntityStateChanged::class.java) shouldBe false
            StateClass.isExposedState(EntityStateChanged::class.java) shouldBe false
        }
    }
}
