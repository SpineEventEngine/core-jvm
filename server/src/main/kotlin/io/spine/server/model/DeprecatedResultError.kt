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

@file:JvmName("DeprecatedResults")

package io.spine.server.model

import io.spine.server.command.DoNothing
import io.spine.server.event.NoReaction
import io.spine.string.Diags
import java.io.Serial
import java.lang.reflect.GenericArrayType
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * Thrown when a receptor returns one of the deprecated signal types of
 * `spine.server.model`, by itself or as a type argument of its return type,
 * such as `Just<Nothing>` or `Optional<Nothing>`.
 *
 * The runtime and the compile-time checks of the CoreJvm Compiler describe such
 * a receptor with the same [deprecatedResult] text.
 *
 * @param method The receptor.
 * @param type The deprecated type the receptor returns.
 */
public class DeprecatedResultError internal constructor(
    method: Method,
    type: Class<*>
) : ModelError(
    deprecatedResult(
        method = Diags.backtick(method.reference()),
        type = type.name,
        noun = MethodNoun.of(method.declaringClass)
    )
) {

    /**
     * Provides the definitions which the runtime and the compile-time checks share.
     */
    public companion object {

        /**
         * The qualified names of the deprecated signal types, each mapped to
         * the qualified name of the type to use instead.
         *
         * The names of the deprecated types are given as text, so that this map
         * outlives the types.
         */
        public val replacements: Map<String, String> = mapOf(
            "io.spine.server.model.Nothing" to NoReaction::class.java.name,
            "io.spine.server.model.DoNothing" to DoNothing::class.java.name
        )

        @Serial
        private const val serialVersionUID: Long = 0L
    }
}

/**
 * Describes a receptor which returns a deprecated signal type, by itself or as
 * a type argument of its return type.
 *
 * Both deprecated types and their replacements are named by their qualified names,
 * since the two `DoNothing` types have the same simple name. For example:
 *
 * ```
 * The method `com.acme.TaskProcess.on(TaskDone)` returns the deprecated
 * `io.spine.server.model.Nothing`. Please use `io.spine.server.event.NoReaction` instead.
 * ```
 *
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskDone)` ``.
 * @param type The qualified name of the deprecated type,
 *   one of the keys of [DeprecatedResultError.replacements].
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If the type is not a deprecated signal type.
 */
public fun deprecatedResult(
    method: String,
    type: String,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    val replacement = requireNotNull(DeprecatedResultError.replacements[type]) {
        "`$type` is not a deprecated signal type."
    }
    return "The $noun $method returns the deprecated `$type`." +
            " Please use `$replacement` instead."
}

/**
 * Throws [DeprecatedResultError] if the given receptor returns a deprecated signal type,
 * by itself or as a type argument of its return type.
 */
internal fun checkNoDeprecatedResult(method: Method) {
    val deprecated = method.genericReturnType
        .classes()
        .firstOrNull { it.name in DeprecatedResultError.replacements }
    if (deprecated != null) {
        throw DeprecatedResultError(method, deprecated)
    }
}

/**
 * Obtains the classes this type is made of: the class itself, or the raw type and
 * the classes of the type arguments of a parameterized type, recursively.
 *
 * Wildcards give the classes of their bounds. Type variables give nothing,
 * since a receptor cannot be generic in its result.
 */
private fun Type.classes(): Sequence<Class<*>> = when (this) {
    is Class<*> -> sequenceOf(this)
    is ParameterizedType ->
        rawType.classes() + actualTypeArguments.asSequence().flatMap { it.classes() }
    is WildcardType ->
        (upperBounds.asSequence() + lowerBounds.asSequence()).flatMap { it.classes() }
    is GenericArrayType -> genericComponentType.classes()
    else -> emptySequence()
}
