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

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldEndWith
import io.spine.query.ColumnName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about a missing column names the type of the record.
 *
 * Supplements `RecordSpecTest`.
 */
@DisplayName("`RecordSpec` should")
internal class RecordSpecSpec {

    private interface NestedRecord : Message

    @Test
    fun `name a nested type of the record which has no requested column`() {
        val spec = RecordSpec(String::class.java, NestedRecord::class.java) { "" }

        val error = shouldThrow<IllegalArgumentException> {
            spec.get(ColumnName.of("missing"))
        }

        error.message shouldEndWith
                "of type `io.spine.server.storage.RecordSpecSpec.NestedRecord`."
    }
}
