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

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`CharSequence` extensions should")
internal class CharSequenceExtsSpec {

    @Test
    fun `give 'an' to a phrase which starts with a vowel letter, whatever its case`() {
        "event reactor".indefiniteArticle() shouldBe "an"
        "aggregate".indefiniteArticle() shouldBe "an"
        "Upcaster".indefiniteArticle() shouldBe "an"
    }

    @Test
    fun `give 'a' to a phrase which starts with a consonant letter`() {
        "process manager".indefiniteArticle() shouldBe "a"
        "Commander".indefiniteArticle() shouldBe "a"
    }

    @Test
    fun `skip the characters before the first letter`() {
        "`@Assign` method".indefiniteArticle() shouldBe "an"
        "`@React` method".indefiniteArticle() shouldBe "a"
    }

    @Test
    fun `give 'a' to a phrase without letters`() {
        "".indefiniteArticle() shouldBe "a"
    }

    @Test
    fun `prefix a phrase with its indefinite article`() {
        "process manager".withIndefiniteArticle() shouldBe "a process manager"
        "event reactor".withIndefiniteArticle() shouldBe "an event reactor"
    }
}
