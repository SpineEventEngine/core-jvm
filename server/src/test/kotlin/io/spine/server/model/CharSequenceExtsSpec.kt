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

package io.spine.server.model

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`CharSequence` extensions should")
internal class CharSequenceExtsSpec {

    @Test
    fun `split an upper camel-case text into words`() {
        "ProcessManager".camelCaseWords() shouldBe listOf("Process", "Manager")
        "AbstractEventReactor".camelCaseWords() shouldBe listOf("Abstract", "Event", "Reactor")
    }

    @Test
    fun `split a lower camel-case text into words`() {
        "lowerCamelCase".camelCaseWords() shouldBe listOf("lower", "Camel", "Case")
    }

    @Test
    fun `keep an acronym in one word`() {
        "HTTPServer".camelCaseWords() shouldBe listOf("HTTP", "Server")
        "ReadIOStream".camelCaseWords() shouldBe listOf("Read", "IO", "Stream")
    }

    @Test
    fun `start a word after a digit`() {
        "Base64Encoder".camelCaseWords() shouldBe listOf("Base64", "Encoder")
    }

    @Test
    fun `give one word for a text without word boundaries`() {
        "Aggregate".camelCaseWords() shouldBe listOf("Aggregate")
        "lower".camelCaseWords() shouldBe listOf("lower")
    }

    @Test
    fun `give no words for an empty text`() {
        "".camelCaseWords().shouldBeEmpty()
    }
}
