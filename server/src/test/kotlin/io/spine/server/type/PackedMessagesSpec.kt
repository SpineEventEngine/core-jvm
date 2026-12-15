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

package io.spine.server.type

import com.google.protobuf.Any
import com.google.protobuf.any
import com.google.protobuf.copy
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.base.Identifier
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("`PackedMessages` should")
internal class PackedMessagesSpec {

    private val packed = Identifier.pack("some-id")
    private val typeName = packed.typeUrl.substringAfterLast('/')

    @ParameterizedTest(name = "replace the prefix `{0}` with the standard one")
    @ValueSource(strings = ["type.spine.io", "type.googleapis.com", "example.org/a/b", "q", ""])
    fun `replace another prefix`(prefix: String) {
        val another = packed.copy { typeUrl = "$prefix/$typeName" }

        another.withStandardPrefix() shouldBe packed
    }

    @Test
    fun `return the same instance, if it has the standard prefix`() {
        packed.withStandardPrefix() shouldBeSameInstanceAs packed
    }

    @Test
    fun `return the same instance, if its type URL has no prefix`() {
        val empty = Any.getDefaultInstance()
        val withoutSlash = any { typeUrl = typeName }

        empty.withStandardPrefix() shouldBeSameInstanceAs empty
        withoutSlash.withStandardPrefix() shouldBeSameInstanceAs withoutSlash
    }
}
