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
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.model.given.receptor.other.PackagePrivateReactors
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MethodNoun` should")
internal class MethodNounSpec {

    @Test
    fun `call methods functions in Kotlin code`() {
        MethodNoun.KOTLIN.word shouldBe "function"
        MethodNoun.JAVA.word shouldBe "method"
    }

    @Test
    fun `read as its word in a text`() {
        "The ${MethodNoun.KOTLIN}" shouldBe "The function"
        "The ${MethodNoun.JAVA}" shouldBe "The method"
    }

    @Test
    fun `tell the noun by the language of the code declaring a class`() {
        MethodNoun.of(ReactingProcess::class.java) shouldBe MethodNoun.KOTLIN
        MethodNoun.of(PackagePrivateReactors::class.java) shouldBe MethodNoun.JAVA
    }
}
