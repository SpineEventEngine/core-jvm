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

package io.spine.testing.server.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about a missing method names the class.
 *
 * Supplements `ModelTestsTest`.
 */
@DisplayName("`ModelTests` should")
internal class ModelTestsSpec {

    private class NestedClass

    @Test
    fun `name a nested class which has no requested method`() {
        val error = shouldThrow<IllegalStateException> {
            ModelTests.getMethod(NestedClass::class.java, "missing")
        }

        error.message shouldBe "No method named `missing` found in class" +
                " `io.spine.testing.server.model.ModelTestsSpec.NestedClass`."
    }
}
