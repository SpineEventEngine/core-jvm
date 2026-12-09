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

import java.lang.reflect.GenericArrayType
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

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
 *
 * Called by the signatures of receptors before they match a method.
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
 * Obtains the classes this type is made of: the class itself, the component class of
 * an array, or the raw type and the classes of the type arguments of a parameterized
 * type, recursively.
 *
 * Wildcards give the classes of their bounds. Type variables give nothing,
 * since a receptor cannot be generic in its result.
 */
private fun Type.classes(): Sequence<Class<*>> = when (this) {
    is Class<*> -> if (isArray) componentType.classes() else sequenceOf(this)
    is ParameterizedType ->
        rawType.classes() + actualTypeArguments.asSequence().flatMap { it.classes() }
    is WildcardType ->
        (upperBounds.asSequence() + lowerBounds.asSequence()).flatMap { it.classes() }
    is GenericArrayType -> genericComponentType.classes()
    else -> emptySequence()
}
