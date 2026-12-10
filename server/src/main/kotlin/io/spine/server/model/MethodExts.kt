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

@file:JvmName("Methods")

package io.spine.server.model

import com.google.common.reflect.TypeToken
import io.spine.string.Diags
import java.lang.reflect.Method
import kotlin.reflect.KMutableProperty
import kotlin.reflect.full.functions
import kotlin.reflect.full.declaredMemberExtensionProperties
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.jvm.javaGetter
import kotlin.reflect.jvm.javaMethod
import kotlin.reflect.jvm.javaSetter
import kotlin.reflect.jvm.kotlinFunction

/**
 * Obtains diagnostic reference to this method.
 *
 * The reference gives the qualified name of the given class, the name of the method
 * without the suffix that the Kotlin compiler adds to the names of `internal` functions,
 * and simple names of the parameter types, if any.
 */
public fun Method.reference(): String {
    val declaringClassName = declaringClass.name
    val paramTypes = parameterTypes
        .map { type: Class<*> -> type.simpleName }
    val parameterTypes = Diags.join(paramTypes)
    return "$declaringClassName.${unmangledName()}($parameterTypes)"
}

/**
 * Obtains the name of this method without the mangling that the Kotlin compiler applies
 * to the names of `internal` functions.
 *
 * The compiler adds a `$` sign followed by the name of the module. A name from the source
 * code may have `$` signs too, and the Java reflection API does not tell `internal` methods
 * from others. So the name of the function is taken from the Kotlin metadata of the declaring
 * class, and the suffix is dropped only when this name and a `$` sign start the name of
 * the method.
 *
 * Any other name is returned as is, such as the name of a method declared in Java. A name
 * with no `$` sign is returned without a look at the metadata.
 */
private fun Method.unmangledName(): String {
    val sourceName = if ('$' in name) kotlinFunction?.name else null
    return sourceName?.takeIf { name.startsWith("$it\$") } ?: name
}

/**
 * Obtains the names of the parameters with default values of the Kotlin function
 * this method is compiled from.
 *
 * Besides the method compiled from the function itself, the compiler generates a method
 * for each overload of a function annotated with `@JvmOverloads`. Such a method has
 * the JVM name of the function, but no Kotlin function of its own, so the function is
 * found by the name.
 *
 * @return the names in the order of declaration, or an empty list if this method is not
 *   compiled from a Kotlin function, or the function has no parameters with default values.
 */
internal fun Method.parametersWithDefaultValues(): List<String> {
    if (!declaringClass.isAnnotationPresent(Metadata::class.java)) {
        return emptyList()
    }
    val functions = kotlinFunction?.let(::listOf)
        ?: declaringClass.kotlin.functions.filter { it.javaMethod?.name == name }
    return functions
        .flatMap { function -> function.parameters.filter { it.isOptional } }
        .mapNotNull { it.name }
        .distinct()
}

/**
 * Obtains the parts of the name of this method which precede a `$` sign, the longest first.
 *
 * For example, `on$custom$module` gives `on$custom` and `on`.
 */
internal fun Method.namePrefixes(): Sequence<String> =
    generateSequence(name.substringBeforeLast('$', missingDelimiterValue = "")) {
        it.substringBeforeLast('$', missingDelimiterValue = "")
    }.takeWhile { it.isNotEmpty() }

/**
 * Obtains the parameter types of this method, with the type variables of its declaring
 * class or interface resolved for the given subclass.
 */
internal fun Method.parameterTypesIn(subclass: Class<*>): List<Class<*>> {
    val type = TypeToken.of(subclass)
    return genericParameterTypes.map { type.resolveType(it).rawType }
}

/**
 * Obtains the accessors of the Kotlin properties which this class declares.
 *
 * Kotlin allows annotating the accessors of a property with the `@get:` and `@set:`
 * use-site targets. The Java reflection API does not tell accessors from other methods,
 * so the properties are taken from the Kotlin metadata of the class.
 *
 * Only a class declared in Kotlin may have properties, so the metadata is read
 * only for such classes.
 *
 * @return the map from each accessor to the reference to its property in backticks
 *   and the kind of the accessor; empty for a class not declared in Kotlin.
 */
internal fun Class<*>.propertyAccessors(): Map<Method, Pair<String, PropertyAccessor>> {
    val metadata = getAnnotation(Metadata::class.java)
    if (metadata?.kind != KOTLIN_CLASS) {
        return emptyMap()
    }
    val kotlinClass = kotlin
    val properties = kotlinClass.declaredMemberProperties +
            kotlinClass.declaredMemberExtensionProperties
    return buildMap {
        properties.forEach { property ->
            val reference = Diags.backtick("$name.${property.name}")
            property.javaGetter?.let { put(it, reference to PropertyAccessor.GETTER) }
            (property as? KMutableProperty<*>)?.javaSetter?.let {
                put(it, reference to PropertyAccessor.SETTER)
            }
        }
    }
}

/**
 * The value of [Metadata.kind] for a class, as opposed to a file facade
 * or a synthetic class.
 */
private const val KOTLIN_CLASS = 1
