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

import com.google.protobuf.Message
import java.lang.reflect.GenericArrayType
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable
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
 * Throws [IllegalOutcomeException] if the given message, returned by a receptor,
 * is of a deprecated signal type.
 *
 * Catches the receptors whose return type, such as `EventMessage`, allows
 * the deprecated types, so that they are not posted as signals.
 */
internal fun checkNotDeprecated(message: Message) {
    val type = message.javaClass.name
    val replacement = DeprecatedResultError.replacements[type] ?: return
    throw IllegalOutcomeException(
        "A receptor returned the deprecated `$type`. Please use `$replacement` instead."
    )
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
 * Obtains the classes this type is made of, recursively.
 *
 * They are the class itself, the generic supertypes of a class which is not a message,
 * such as the element type of a class extending `ArrayList<Nothing>`, the component
 * type of an array, the owner type, the raw type, and the type arguments of a parameterized type,
 * and the bounds of wildcards and type variables.
 */
private fun Type.classes(): List<Class<*>> {
    val found = mutableListOf<Class<*>>()
    collectClasses(this, mutableSetOf(), found)
    return found
}

private fun collectClasses(type: Type, visited: MutableSet<Type>, found: MutableList<Class<*>>) {
    if (!visited.add(type)) {
        return
    }
    val parts: List<Type> = when (type) {
        is Class<*> -> type.parts(found)
        is ParameterizedType ->
            listOfNotNull(type.ownerType, type.rawType) + type.actualTypeArguments
        is WildcardType -> type.upperBounds.asList() + type.lowerBounds
        is TypeVariable<*> -> type.bounds.asList()
        is GenericArrayType -> listOf(type.genericComponentType)
        else -> listOf()
    }
    parts.forEach { collectClasses(it, visited, found) }
}

/**
 * Adds this class to the found ones, unless it is an array, and obtains the types
 * to look into further: the component type of an array, or the generic supertypes
 * of a class which is not a message.
 */
private fun Class<*>.parts(found: MutableList<Class<*>>): List<Type> {
    if (isArray) {
        return listOf(componentType)
    }
    found.add(this)
    val isMessage = Message::class.java.isAssignableFrom(this)
    return if (isMessage) listOf() else listOfNotNull(genericSuperclass) + genericInterfaces
}
