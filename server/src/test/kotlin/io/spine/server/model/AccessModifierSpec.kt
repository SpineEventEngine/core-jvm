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

import io.kotest.inspectors.forAll
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.spine.server.model.AccessModifier.KOTLIN_INTERNAL
import io.spine.server.model.AccessModifier.PUBLIC
import io.spine.server.model.given.method.FunctionOfGenericClass
import io.spine.server.model.given.method.FunctionWithDefault
import io.spine.server.model.given.method.FunctionsOfInternalClass
import io.spine.server.model.given.method.FunctionsOfPublicClass
import io.spine.server.model.given.method.OverloadsOfInternalClass
import io.spine.server.model.given.method.OverloadsOfPublicClass
import io.spine.server.model.given.method.PrivateJavaClass
import io.spine.server.model.given.method.PublicOverloads
import java.lang.reflect.Method
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

@DisplayName("`AccessModifier` should")
internal class AccessModifierSpec {

    @ParameterizedTest
    @ValueSource(
        strings = [
            "internalPlain", "internalGeneric", "internalParameterized", "internalNullable"
        ]
    )
    fun `recognize an 'internal' function of a 'public' class`(name: String) {
        modifierOf<FunctionsOfPublicClass>(name) shouldBe KOTLIN_INTERNAL
    }

    @ParameterizedTest
    @ValueSource(strings = ["plain", "generic", "parameterized", "nullable"])
    fun `treat a 'public' function of an 'internal' class as 'internal'`(name: String) {
        modifierOf<FunctionsOfInternalClass>(name) shouldBe KOTLIN_INTERNAL
    }

    @ParameterizedTest
    @ValueSource(strings = ["plain", "generic", "parameterized", "nullable"])
    fun `treat a 'public' function of a 'private' class as 'internal'`(name: String) {
        modifierOf<FunctionsOfPrivateClass>(name) shouldBe KOTLIN_INTERNAL
    }

    @Test
    fun `treat a function accepting a type variable of an 'internal' class as 'internal'`() {
        modifierOf<FunctionOfGenericClass<*>>("typed") shouldBe KOTLIN_INTERNAL
    }

    @ParameterizedTest
    @ValueSource(strings = ["plain", "generic", "parameterized", "nullable"])
    fun `recognize a 'public' function of a 'public' class`(name: String) {
        modifierOf<FunctionsOfPublicClass>(name) shouldBe PUBLIC
    }

    @Test
    fun `recognize the overloads of an 'internal' function`() {
        overloadsIn<OverloadsOfPublicClass>().forAll {
            AccessModifier.fromMethod(it) shouldBe KOTLIN_INTERNAL
        }
    }

    @Test
    fun `treat the overloads of a 'public' function of an 'internal' class as 'internal'`() {
        overloadsIn<OverloadsOfInternalClass>().forAll {
            AccessModifier.fromMethod(it) shouldBe KOTLIN_INTERNAL
        }
    }

    @Test
    fun `recognize the overloads of a 'public' function of a 'public' class`() {
        overloadsIn<PublicOverloads>().forAll {
            AccessModifier.fromMethod(it) shouldBe PUBLIC
        }
    }

    @Test
    fun `not apply Kotlin visibility to a method of a 'private' Java class`() {
        val method = PrivateJavaClass.get().function("plain")

        AccessModifier.fromMethod(method) shouldBe PUBLIC
    }

    @Test
    fun `accept a method of a class generated for a lambda`() {
        // Makes the compiler generate a class with the Kotlin metadata
        // instead of using `invokedynamic`.
        val lambda = @JvmSerializableLambda { value: String -> value.length }
        val method = lambda.javaClass.getDeclaredMethod("invoke", String::class.java)

        AccessModifier.fromMethod(method) shouldBe PUBLIC
    }

    @Test
    fun `not take a synthetic method for the function it serves`() {
        val method = FunctionWithDefault::class.java.declaredMethods
            .single { it.name == "on\$default" }

        // The function `on` is effectively `internal`, as its class is.
        AccessModifier.fromMethod(method) shouldBe PUBLIC
    }
}

/**
 * Obtains the access modifier of the method compiled from the function with
 * the given name in the class [T].
 */
private inline fun <reified T : Any> modifierOf(function: String): AccessModifier =
    AccessModifier.fromMethod(T::class.java.function(function))

/**
 * Obtains the methods compiled from the function `on` annotated with `@JvmOverloads`
 * in the class [T]: the function itself and its two overloads.
 */
private inline fun <reified T : Any> overloadsIn(): List<Method> =
    T::class.java.declaredMethods
        .filter { !it.isSynthetic && it.name.substringBefore('$') == "on" }
        .also { it shouldHaveSize 3 }

/**
 * Finds the method compiled from the function with the given name.
 *
 * The name of an `internal` function in the bytecode is followed by a `$` sign and
 * the name of the module.
 */
private fun Class<*>.function(name: String): Method =
    declaredMethods.single { it.name.substringBefore('$') == name }

/**
 * A `private` class with `public` functions that accept parameters of various types.
 *
 * The class is declared here, as a `private` class is not visible outside its file.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
private class FunctionsOfPrivateClass {

    fun plain(value: String) = Unit

    fun <E : CharSequence> generic(value: E) = Unit

    fun parameterized(values: List<String>) = Unit

    fun nullable(value: String?) = Unit
}
