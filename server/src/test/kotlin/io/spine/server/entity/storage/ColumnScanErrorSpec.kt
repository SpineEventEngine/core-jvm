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

package io.spine.server.entity.storage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldEndWith
import io.spine.base.EntityState
import io.spine.server.entity.AbstractEntity
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The error of `SpecScanner` about the columns of an entity state should")
internal class ColumnScanErrorSpec {

    /**
     * An entity state with the `Column` class which lacks the generated `definitions()` method.
     */
    private interface BrokenState : EntityState<String> {

        @Suppress("unused") // Looked up by `SpecScanner`.
        class Column
    }

    private class BrokenEntity(id: String) : AbstractEntity<String, BrokenState>(id)

    @Test
    fun `name the nested class of the state`() {
        val error = shouldThrow<IllegalStateException> {
            SpecScanner.scan(BrokenEntity::class.java)
        }

        error.message shouldEndWith "of the entity state type" +
                " `io.spine.server.entity.storage.ColumnScanErrorSpec.BrokenState`."
    }
}
