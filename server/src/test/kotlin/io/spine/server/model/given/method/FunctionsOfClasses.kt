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

package io.spine.server.model.given.method

/**
 * A `public` class with `public` and `internal` functions that accept parameters
 * of various types.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
class FunctionsOfPublicClass {

    fun plain(value: String) = Unit

    fun <E : CharSequence> generic(value: E) = Unit

    fun parameterized(values: List<String>) = Unit

    fun nullable(value: String?) = Unit

    internal fun internalPlain(value: String) = Unit

    internal fun <E : CharSequence> internalGeneric(value: E) = Unit

    internal fun internalParameterized(values: List<String>) = Unit

    internal fun internalNullable(value: String?) = Unit
}

/**
 * An `internal` class with `public` functions that accept parameters of various types.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
internal class FunctionsOfInternalClass {

    fun plain(value: String) = Unit

    fun <E : CharSequence> generic(value: E) = Unit

    fun parameterized(values: List<String>) = Unit

    fun nullable(value: String?) = Unit
}

/**
 * An `internal` class with a `public` function whose parameter is of a type variable
 * of the class.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The function is accessed via reflection.
internal class FunctionOfGenericClass<T> {

    fun typed(value: T) = Unit
}

/**
 * An `internal` class with a function that has a default value of its parameter.
 *
 * For such a function, the compiler generates a `public` synthetic `static` method
 * named `on$default`, which supplies the default value.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The function is accessed via reflection.
internal class FunctionWithDefault {

    fun on(value: String = "") = Unit
}

/**
 * A `public` class with an `internal` function annotated with `@JvmOverloads`.
 *
 * The compiler generates a method for each overload, which does not have
 * a Kotlin function of its own.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
class OverloadsOfPublicClass {

    @JvmOverloads
    internal fun on(value: String, extra: String = "", count: Int = 0) = Unit
}

/**
 * An `internal` class with a `public` function annotated with `@JvmOverloads`.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
internal class OverloadsOfInternalClass {

    @JvmOverloads
    fun on(value: String, extra: String = "", count: Int = 0) = Unit
}

/**
 * A `public` class with a `public` function annotated with `@JvmOverloads`.
 */
@Suppress("UNUSED_PARAMETER", "unused") // The functions are accessed via reflection.
class PublicOverloads {

    @JvmOverloads
    fun on(value: String, extra: String = "", count: Int = 0) = Unit
}
