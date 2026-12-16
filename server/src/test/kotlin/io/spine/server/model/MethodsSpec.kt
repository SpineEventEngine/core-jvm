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

import io.kotest.assertions.withClue
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.spine.server.model.given.method.DollarSignFunctions
import io.spine.server.model.given.method.DollarSignMethods
import java.lang.reflect.Method
import kotlin.reflect.jvm.javaMethod
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Methods` should")
internal class MethodsSpec {

    private val functions = DollarSignFunctions::class.java.name

    @Test
    fun `keep a dollar sign in the name of a Java method`() {
        val method = DollarSignMethods::class.java.getMethod("on\$custom", String::class.java)

        method.reference() shouldBe "${DollarSignMethods::class.java.name}.on\$custom(String)"
    }

    @Test
    fun `keep a dollar sign in the name of a Kotlin function`() {
        val method = DollarSignFunctions::`on$custom`.javaMethod.shouldNotBeNull()

        method.reference() shouldBe "$functions.on\$custom(String)"
    }

    @Test
    fun `drop the suffix which the Kotlin compiler adds to the name of an 'internal' function`() {
        val method = DollarSignFunctions::on.javaMethod.shouldNotBeNull()
        withClue("The name in the bytecode should have the suffix.") {
            method.name shouldStartWith "on\$"
        }

        method.reference() shouldBe "$functions.on(String)"
    }

    @Test
    fun `drop only that suffix from an 'internal' function whose name has a dollar sign`() {
        val method = DollarSignFunctions::`on$other`.javaMethod.shouldNotBeNull()
        withClue("The name in the bytecode should have the suffix.") {
            method.name shouldStartWith "on\$other\$"
        }

        method.reference() shouldBe "$functions.on\$other(String)"
    }

    @Test
    fun `name a nested class with dots, keeping a dollar sign in the name of its method`() {
        val method = NestedFunctions::`on$custom`.javaMethod.shouldNotBeNull()

        method.reference() shouldBe
                "io.spine.server.model.MethodsSpec.NestedFunctions.on\$custom(String)"
    }

    @Test
    fun `find no property accessors in the class of a Kotlin file`() {
        val fileClass = Method::reference.javaMethod.shouldNotBeNull().declaringClass

        fileClass.propertyAccessors().shouldBeEmpty()
    }

    private class NestedFunctions {

        @Suppress("FunctionName", "UNUSED_PARAMETER") // Tests a name with a dollar sign.
        fun `on$custom`(value: String) = Unit
    }
}
