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

package io.spine.server.stand

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ReadSideField` should")
internal class ReadSideFieldSpec {

    @Test
    fun `have no index and no key, unless they are given`() {
        val field = ReadSideField("featured")

        field.index.shouldBeNull()
        field.key.shouldBeNull()
    }

    @Test
    fun `be equal to a place with the same name, index, and key`() {
        ReadSideField("notes", index = 2) shouldBe ReadSideField("notes", index = 2)
        ReadSideField("notes", index = 2) shouldNotBe ReadSideField("notes", index = 3)
        ReadSideField("pinned", key = "a") shouldBe ReadSideField("pinned", key = "a")
        ReadSideField("pinned", key = "a") shouldNotBe ReadSideField("notes", key = "a")
    }

    @Test
    fun `refuse to have both an index and a key`() {
        val exception = shouldThrow<IllegalArgumentException> {
            ReadSideField("notes", index = 0, key = "a")
        }
        exception.message shouldContain "notes"
    }

    @Test
    fun `print the name of a field that holds one message`() {
        ReadSideField("featured").toString() shouldBe "featured"
    }

    @Test
    fun `print the index of an item of a repeated field`() {
        ReadSideField("notes", index = 2).toString() shouldBe "notes[2]"
    }

    @Test
    fun `print the key of an entry of a map field`() {
        ReadSideField("pinned", key = "welcome").toString() shouldBe "pinned[welcome]"
    }
}
