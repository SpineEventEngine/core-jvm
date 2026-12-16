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

package io.spine.server.storage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import io.spine.server.storage.given.TestColumnMapping
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about an unsupported column type names the type.
 *
 * Supplements `AbstractColumnMappingTest`.
 */
@DisplayName("`AbstractColumnMapping` should")
internal class AbstractColumnMappingSpec {

    @Test
    fun `name a local class which it does not support`() {
        class LocalType

        val error = shouldThrow<IllegalArgumentException> {
            TestColumnMapping().of(LocalType::class.java)
        }

        error.message shouldContain "`${LocalType::class.java.name}`"
    }
}
