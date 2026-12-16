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

package io.spine.server.tuple

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldContain
import io.spine.test.client.app.CountActiveUsers
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about a default value names the class of the message.
 *
 * Supplements `ElementTest`.
 */
@DisplayName("`Element` should")
internal class ElementSpec {

    @Test
    fun `name a nested class of the message which has the default value`() {
        val error = shouldThrow<IllegalArgumentException> {
            Element(CountActiveUsers.Query.getDefaultInstance())
        }

        error.message shouldContain "`io.spine.test.client.app.CountActiveUsers.Query`"
    }
}
