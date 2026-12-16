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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about an unsupported ordering comparison names the type.
 *
 * Supplements `FiltersTest`.
 */
@DisplayName("`Filters` should")
internal class FiltersSpec {

    @Test
    fun `name a local class which does not support the ordering comparison`() {
        class LocalType

        val error = shouldThrow<IllegalArgumentException> {
            Filters.gt("some_field", LocalType())
        }

        error.message shouldBe "The type `${LocalType::class.java.name}`" +
                " is not supported for the ordering comparison."
    }
}
