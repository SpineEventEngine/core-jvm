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

package io.spine.server.event

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldEndWith
import io.spine.core.Command
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.Serial

@DisplayName("`reject()` should")
internal class RejectFunctionSpec {

    @Test
    fun `refuse a throwable which is not caused by a rejection, naming the nested class`() {
        val error = shouldThrow<IllegalArgumentException> {
            reject(Command.getDefaultInstance(), IllegalStateException(NestedFailure()))
        }

        error.message shouldEndWith
                "has the type `io.spine.server.event.RejectFunctionSpec.NestedFailure`." +
                " Expected: `io.spine.base.RejectionThrowable`."
    }

    private class NestedFailure : RuntimeException() {

        private companion object {

            @Serial
            private const val serialVersionUID: Long = 0L
        }
    }
}
