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

@file:JvmName("ReceptorPlacement")

package io.spine.server.model

import com.google.common.reflect.TypeToken
import io.spine.string.Diags
import java.lang.reflect.Method
import java.lang.reflect.Modifier.isPrivate
import java.lang.reflect.Modifier.isProtected
import java.lang.reflect.Modifier.isPublic
import java.lang.reflect.Modifier.isStatic
import kotlin.reflect.KMutableProperty
import kotlin.reflect.full.declaredMemberExtensionProperties
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.jvm.javaGetter
import kotlin.reflect.jvm.javaSetter

/**
 * Ensures that the given class has no misplaced receptors, if it is a handler class.
 *
 * Looks at the methods of the class, of its superclasses up to its base class, and of
 * the interfaces they implement, and applies the rules described in [Receptors].
 *
 * Bridge methods are skipped, since they repeat the annotations of the methods they call.
 * Other synthetic methods are checked, as the framework calls them too: the Kotlin compiler
 * marks as synthetic the functions annotated with [JvmSynthetic].
 *
 * Each method is reported once per annotation, for the first rule it breaks.
 *
 * @param cls The class to check. A class which derives from no class declaring [Receptors]
 *   is not a handler class, and passes.
 * @throws MisplacedReceptorError If the class has misplaced receptors.
 */
internal fun checkReceptorPlacement(cls: Class<*>) {
    val baseClass = cls.handlerBaseClass() ?: return
    val problems = cls.typesBelow(baseClass)
        .flatMap { it.declaredMethods.asSequence() }
        .filterNot { it.isBridge }
        .flatMap { method -> method.receptorAnnotations().map { method to it } }
        .mapNotNull { (method, annotation) ->
            val noun = MethodNoun.of(method.declaringClass)
            when {
                !baseClass.supports(annotation) ->
                    unsupportedReceptor(baseClass, method.quotedReference(), annotation, noun)
                isStatic(method.modifiers) ->
                    staticReceptor(method.quotedReference(), annotation, noun)
                else -> method.accessedProperty()
                    ?.let { (property, accessor) ->
                        accessorReceptor(property, accessor, annotation)
                    }
                    ?: inheritedReceptorOrNull(cls, baseClass, method, annotation, noun)
            }
        }
        .toList()
    if (problems.isNotEmpty()) {
        throw MisplacedReceptorError(
            handlerClass = cls,
            baseClass = baseClass,
            problems = problems
        )
    }
}

/**
 * Describes the given receptor as [inherited][inheritedReceptor], if the class
 * declares no override of it with the same annotation.
 *
 * @return the description, or `null` if the receptor is declared or overridden
 *   by the class itself.
 */
private fun inheritedReceptorOrNull(
    cls: Class<*>,
    baseClass: Class<*>,
    method: Method,
    annotation: Class<out Annotation>,
    noun: MethodNoun
): String? {
    if (method.declaringClass == cls || cls.overrides(method, annotation)) {
        return null
    }
    return inheritedReceptor(
        baseClass = baseClass,
        method = method.quotedReference(),
        annotation = annotation,
        handlerClass = Diags.backtick(cls.name),
        noun = noun
    )
}

/**
 * Finds the Kotlin property whose accessor is this method.
 *
 * Kotlin allows annotating the accessors of a property with the `@get:` and `@set:`
 * use-site targets. The Java reflection API does not tell accessors from other methods,
 * so the properties of the declaring class are taken from its Kotlin metadata.
 * The method is an accessor if it is the getter or the setter of one of them.
 *
 * Only a class declared in Kotlin may have properties, so the metadata is read
 * only for such classes.
 *
 * @return the reference to the property in backticks and the accessor, or `null` if
 *   this method is not an accessor of a property.
 */
private fun Method.accessedProperty(): Pair<String, PropertyAccessor>? {
    val metadata = declaringClass.getAnnotation(Metadata::class.java)
    if (metadata?.kind != KOTLIN_CLASS) {
        return null
    }
    val kotlinClass = declaringClass.kotlin
    val properties = kotlinClass.declaredMemberProperties +
            kotlinClass.declaredMemberExtensionProperties
    for (property in properties) {
        val accessor = when (this) {
            property.javaGetter -> PropertyAccessor.GETTER
            (property as? KMutableProperty<*>)?.javaSetter -> PropertyAccessor.SETTER
            else -> null
        }
        if (accessor != null) {
            return Diags.backtick("${declaringClass.name}.${property.name}") to accessor
        }
    }
    return null
}

/**
 * The value of [Metadata.kind] for a class, as opposed to a file facade
 * or a synthetic class.
 */
private const val KOTLIN_CLASS = 1

/**
 * Obtains this class, its superclasses below the given base class, and the interfaces
 * these classes implement, directly or through other interfaces.
 *
 * The base class, its superclasses, and the interfaces only they implement are not included.
 */
private fun Class<*>.typesBelow(baseClass: Class<*>): Sequence<Class<*>> {
    val classes = generateSequence(this) { it.superclass }
        .takeWhile { it != baseClass && it != Any::class.java }
        .toList()
    val interfaces = LinkedHashSet<Class<*>>()
    val pending = ArrayDeque(classes.flatMap { it.interfaces.asList() })
    while (pending.isNotEmpty()) {
        val type = pending.removeFirst()
        if (interfaces.add(type)) {
            pending.addAll(type.interfaces)
        }
    }
    return (classes + interfaces).asSequence()
}

/**
 * Obtains the receptor annotations of this method.
 */
private fun Method.receptorAnnotations(): List<Class<out Annotation>> =
    Receptors.all.filter { isAnnotationPresent(it) }

/**
 * Obtains the [reference] to this method in backticks.
 *
 * The reference is obtained only for a misplaced receptor, since its name may be read
 * from the Kotlin metadata, which takes time.
 */
private fun Method.quotedReference(): String = Diags.backtick(reference())

/**
 * Tells if this class declares a method which overrides the given one
 * and carries the given annotation.
 *
 * Overriding follows the rules of the JVM. A method of this class overrides
 * a method of a supertype if it has the same name and the same parameter types, once
 * the type variables of the supertype are resolved for this class, and if the overridden
 * method is `public`, `protected`, or package-private in the package of this class.
 * It also overrides the method through a method of a class in between which overrides it,
 * as when a class of the same package overrides a package-private method with
 * a `public` one.
 *
 * For example, `handle(C)` of `SingleCommandAssignee<C>` is overridden by
 * `handle(MyCommand)` in a class that extends `SingleCommandAssignee<MyCommand>`.
 */
private fun Class<*>.overrides(method: Method, annotation: Class<out Annotation>): Boolean {
    if (isPrivate(method.modifiers) || isStatic(method.modifiers)) {
        return false
    }
    val override = classesBelow(method.declaringClass)
        .fold(method) { overridden, cls -> cls.overrideOf(overridden) ?: overridden }
    return override.declaringClass == this && override.isAnnotationPresent(annotation)
}

/**
 * Obtains the classes from this class up to the given supertype which derive from it,
 * the topmost class first.
 *
 * The supertype itself is not included.
 */
private fun Class<*>.classesBelow(supertype: Class<*>): List<Class<*>> =
    generateSequence(this) { it.superclass }
        .takeWhile { it != supertype }
        .filter { supertype.isAssignableFrom(it) }
        .toList()
        .asReversed()

/**
 * Obtains the method which this class declares to override the given method
 * of its supertype directly, or `null` if the class declares no such method.
 *
 * The Kotlin compiler compiles a `public` override of an `internal` method to a method
 * with the name from the source code and a bridge which calls it. The bridge has the name
 * of the overridden method: the name from the source code, a `$` sign, and the name of
 * the module. Only such a bridge proves that a method whose name starts the name of
 * the bridge is an override: a name that differs after a `$` sign is otherwise a different
 * method, as is an `internal` method of another module.
 *
 * A name from the source code may have `$` signs too. So the method which the bridge calls
 * is the one with the longest part of the bridge name before a `$` sign.
 */
private fun Class<*>.overrideOf(method: Method): Method? {
    if (!mayOverride(method)) {
        return null
    }
    val parameterTypes = method.parameterTypesIn(this)
    return overridingMethod(method.name, parameterTypes)
        ?: declaredMethods.firstOrNull {
            it.isBridge && it.name == method.name &&
                    (it.parameterTypes.asList() == parameterTypes ||
                            it.parameterTypes.contentEquals(method.parameterTypes))
        }?.namePrefixes()
            ?.firstNotNullOfOrNull { overridingMethod(it, parameterTypes) }
}

/**
 * Obtains the method of this class with the given name and parameter types which may
 * override a method of a supertype, or `null` if the class declares no such method.
 */
private fun Class<*>.overridingMethod(name: String, parameterTypes: List<Class<*>>): Method? =
    declaredMethods.firstOrNull {
        !it.isBridge &&
                !isPrivate(it.modifiers) &&
                !isStatic(it.modifiers) &&
                it.name == name &&
                it.parameterTypes.asList() == parameterTypes
    }

/**
 * Tells if a method of this class may override the given method of its supertype.
 *
 * A package-private method may be overridden only in its own package.
 */
private fun Class<*>.mayOverride(method: Method): Boolean {
    val modifiers = method.modifiers
    return isPublic(modifiers) || isProtected(modifiers) ||
            (packageName == method.declaringClass.packageName &&
                    classLoader == method.declaringClass.classLoader)
}

/**
 * Obtains the parameter types of this method, with the type variables of its declaring
 * class or interface resolved for the given subclass.
 */
private fun Method.parameterTypesIn(subclass: Class<*>): List<Class<*>> {
    val type = TypeToken.of(subclass)
    return genericParameterTypes.map { type.resolveType(it).rawType }
}
