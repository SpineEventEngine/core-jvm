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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("`TypeUrlFields` should")
internal class TypeUrlFieldsSpec {

    @ParameterizedTest(name = "obtain the type name from `{0}`")
    @ValueSource(
        strings = [
            "p/acme.Task",
            "type.spine.io/acme.Task",
            "example.org/a/acme.Task",
            "/acme.Task"
        ]
    )
    fun `obtain the type name whatever the prefix is`(typeUrl: String) {
        typeNameIn(typeUrl) shouldBe TypeName.of("acme.Task")
    }

    @Test
    fun `obtain the type name from a value that has no prefix`() {
        typeNameIn("acme.Task") shouldBe TypeName.of("acme.Task")
    }

    @ParameterizedTest(name = "reject `{0}`")
    @ValueSource(strings = ["", "  ", "type.spine.io/", "type.spine.io/  "])
    fun `reject a value without a type name, telling the value`(value: String) {
        val error = shouldThrow<IllegalArgumentException> {
            typeNameIn(value)
        }
        error.message shouldContain "`$value`"
    }

    @Test
    fun `remove the prefix from a value of any form`() {
        withoutUrlPrefix("type.spine.io/acme.Task") shouldBe "acme.Task"
        withoutUrlPrefix("acme.Task") shouldBe "acme.Task"
        withoutUrlPrefix("type.spine.io/") shouldBe ""
        withoutUrlPrefix("") shouldBe ""
    }
}
