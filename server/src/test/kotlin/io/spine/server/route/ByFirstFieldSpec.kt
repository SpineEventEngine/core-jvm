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

package io.spine.server.route

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldEndWith
import io.spine.base.EventMessage
import io.spine.core.EventContext
import io.spine.test.route.UserRegistered
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ByFirstField` should")
internal class ByFirstFieldSpec {

    private class NestedId

    @Test
    fun `name a nested class of the expected ID when the field has another type`() {
        val route = ByFirstField<NestedId, EventMessage, EventContext>(NestedId::class.java)

        val error = shouldThrow<IllegalStateException> {
            route(UserRegistered.getDefaultInstance(), EventContext.getDefaultInstance())
        }

        error.message shouldEndWith "has the type `java.lang.Long` which is not assignable from" +
                " the expected ID type `io.spine.server.route.ByFirstFieldSpec.NestedId`."
    }
}
