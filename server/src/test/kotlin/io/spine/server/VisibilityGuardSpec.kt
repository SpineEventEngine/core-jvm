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

package io.spine.server

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.base.EntityState
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the errors about a missing repository name the class of the entity state.
 *
 * Supplements `VisibilityGuardTest`.
 */
@DisplayName("The error about a missing repository should name a nested state class")
internal class VisibilityGuardSpec {

    private interface NestedState : EntityState<String>

    private val stateClass = "io.spine.server.VisibilityGuardSpec.NestedState"

    @Test
    fun `when thrown by 'VisibilityGuard'`() {
        val guard = VisibilityGuard.newInstance()

        val error = shouldThrow<IllegalStateException> {
            guard.repositoryFor(NestedState::class.java)
        }

        error.message shouldBe
                "A repository for the state class `$stateClass` is not registered."
    }

    @Test
    fun `when thrown by a Bounded Context`() {
        BoundedContextBuilder.assumingTests().build().use { context ->
            val error = shouldThrow<IllegalStateException> {
                context.internalAccess().findRepository(NestedState::class.java)
            }

            error.message shouldBe
                    "No repository found for the entity state class `$stateClass`."
        }
    }
}
