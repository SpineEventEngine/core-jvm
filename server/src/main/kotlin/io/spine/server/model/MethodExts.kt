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
import io.spine.type.sourceName
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import kotlin.reflect.KFunction
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KParameter
import kotlin.reflect.full.companionObject
import kotlin.reflect.full.declaredMemberExtensionProperties
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.functions
import kotlin.reflect.jvm.javaGetter
import kotlin.reflect.jvm.javaMethod
import kotlin.reflect.jvm.javaSetter
import kotlin.reflect.jvm.kotlinFunction

/**
 * Obtains diagnostic reference to this method.
 *
 * The reference is the [short reference][shortReference] prefixed with the qualified name
 * of the declaring class.
 */
public fun Method.reference(): String = "${declaringClass.sourceName()}.${shortReference()}"

/**
 * Obtains the reference to this method within its class, such as `on(TaskDone)`.
 *
 * The reference gives the name of the method without the suffix that the Kotlin compiler
 * adds to the names of `internal` functions, and simple names of the parameter types, if any.
 * It suits a text which already names the class.
 */
internal fun Method.shortReference(): String {
    val paramTypes = parameterTypes
        .map { type: Class<*> -> type.simpleName }
    val parameterTypes = Diags.join(paramTypes)
    return "${unmangledName()}($parameterTypes)"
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
 * for each overload of a function annotated with `@JvmOverloads`. Such a method has no
 * Kotlin function of its own, so the function which generates it is looked up
 * in the declaring class.
 *
 * A function which overrides another one cannot declare default values, but inherits
 * those of the overridden function. So the default values of an override are not reported.
 *
 * @return the names in the order of declaration, or an empty list if this method is not
 *   compiled from a Kotlin function, or the function declares no parameters
 *   with default values.
 */
internal fun Method.parametersWithDefaultValues(): List<String> {
    if (!declaringClass.isAnnotationPresent(Metadata::class.java) || overridesAnother()) {
        return emptyList()
    }
    val function = kotlinFunction
        ?: declaringClass.kotlin.functions.firstOrNull { it.generates(this) }
    return function?.parameters
        ?.filter { it.isOptional }
        ?.mapNotNull { it.name }
        .orEmpty()
}

/**
 * Tells if the given method is an overload which the compiler generates for this function
 * annotated with `@JvmOverloads`.
 *
 * Such an overload has the JVM name and the access modifier of the function, and lacks
 * some of its parameters with default values, starting from the last one.
 */
private fun KFunction<*>.generates(method: Method): Boolean {
    val compiled = javaMethod?.takeIf {
        it.name == method.name && it.access() == method.access()
    } ?: return false
    val params = parameters.filter { it.kind != KParameter.Kind.INSTANCE }
    val types = compiled.parameterTypes.toList()
    val methodTypes = method.parameterTypes.toList()
    val optional = params.indices.filter { params[it].isOptional }
    return (1..optional.size).any { dropped ->
        val omitted = optional.takeLast(dropped).toSet()
        types.filterIndexed { index, _ -> index !in omitted } == methodTypes
    }
}

/**
 * Tells if this method overrides a method of a superclass or an interface.
 */
private fun Method.overridesAnother(): Boolean =
    TypeToken.of(declaringClass).types.rawTypes()
        .filter { it != declaringClass }
        .any { type ->
            type.declaredMethods.any {
                !Modifier.isPrivate(it.modifiers) &&
                        it.name == name &&
                        it.parameterTypes.contentEquals(parameterTypes)
            }
        }

/**
 * Obtains the JVM access modifier of this method, or `0` if the method is package-private.
 */
private fun Method.access(): Int =
    modifiers and (Modifier.PUBLIC or Modifier.PROTECTED or Modifier.PRIVATE)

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
 * Obtains those of the [receptor annotations][Receptors.all] which this method has.
 *
 * Other annotations of the method are not included.
 */
internal fun Method.receptorAnnotations(): List<Class<out Annotation>> =
    Receptors.all.filter { isAnnotationPresent(it) }

/**
 * Obtains the accessors of Kotlin properties among the methods which this class declares.
 *
 * Kotlin allows annotating the accessors of a property with the `@get:` and `@set:`
 * use-site targets. The Java reflection API does not tell accessors from other methods,
 * so the properties are taken from the Kotlin metadata of the class.
 *
 * The accessors are those of the properties which the class itself declares, and
 * the `static` accessors of the [JvmStatic] properties of its companion object.
 * The latter are included only if they have receptor annotations.
 *
 * Only a class declared in Kotlin may have properties, so the metadata is read
 * only for such classes.
 *
 * @return the map from each accessor to the reference to its property in backticks
 *   and the kind of the accessor; empty for a class not declared in Kotlin.
 *   The reference names the class which declares the property: for a property of
 *   a companion object, it is the class of the companion object.
 */
internal fun Class<*>.propertyAccessors(): Map<Method, Pair<String, PropertyAccessor>> =
    declaredPropertyAccessors() + staticCompanionAccessors()

/**
 * Obtains the `static` methods of this class which have receptor annotations and are
 * the accessors of the [JvmStatic] properties of its companion object.
 *
 * The Kotlin compiler generates such an accessor in both classes, with the same name,
 * parameters, and annotations. The metadata of this class does not mention the property,
 * so it is taken from the metadata of the companion object.
 *
 * The metadata of the companion object is read only if there are `static` methods with
 * receptor annotations. A class without misplaced receptors has none.
 *
 * The return types are compared too, as a function may differ from a setter only in
 * the type it returns.
 */
private fun Class<*>.staticCompanionAccessors(): Map<Method, Pair<String, PropertyAccessor>> {
    val staticMethods = declaredMethods.filter {
        Modifier.isStatic(it.modifiers) && it.receptorAnnotations().isNotEmpty()
    }
    if (staticMethods.isEmpty() || !isDeclaredInKotlin()) {
        return emptyMap()
    }
    val accessors = kotlin.companionObject?.java?.declaredPropertyAccessors().orEmpty()
    return buildMap {
        accessors.forEach { (accessor, description) ->
            staticMethods.firstOrNull {
                it.name == accessor.name &&
                        it.returnType == accessor.returnType &&
                        it.parameterTypes.contentEquals(accessor.parameterTypes)
            }?.let { put(it, description) }
        }
    }
}

/**
 * Obtains the accessors of the Kotlin properties which this class declares itself.
 *
 * See [propertyAccessors] for the content of the map.
 */
private fun Class<*>.declaredPropertyAccessors(): Map<Method, Pair<String, PropertyAccessor>> {
    if (!isDeclaredInKotlin()) {
        return emptyMap()
    }
    val kotlinClass = kotlin
    val properties = kotlinClass.declaredMemberProperties +
            kotlinClass.declaredMemberExtensionProperties
    return buildMap {
        properties.forEach { property ->
            val reference = Diags.backtick("${sourceName()}.${property.name}")
            property.javaGetter?.let { put(it, reference to PropertyAccessor.GETTER) }
            (property as? KMutableProperty<*>)?.javaSetter?.let {
                put(it, reference to PropertyAccessor.SETTER)
            }
        }
    }
}

/**
 * Tells if this is a class, an interface, or an object declared in Kotlin.
 */
private fun Class<*>.isDeclaredInKotlin(): Boolean =
    getAnnotation(Metadata::class.java)?.kind == KOTLIN_CLASS

/**
 * The value of [Metadata.kind] for a class, as opposed to a file facade
 * or a synthetic class.
 */
private const val KOTLIN_CLASS = 1
