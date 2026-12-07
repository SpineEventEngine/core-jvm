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

/**
 * Ensures that the given class has no misplaced receptors, if it is a handler class.
 *
 * Looks at the methods of the class, of its superclasses up to the base class of
 * its kind, and of the interfaces they implement, and applies the rules described
 * in [Receptors].
 *
 * Bridge methods are skipped, since they repeat the annotations of the methods they call.
 * Other synthetic methods are checked: the Kotlin compiler marks as synthetic the functions
 * annotated with [JvmSynthetic], and such a function may carry a misplaced receptor too.
 *
 * @param cls The class to check. A class which derives from no class declaring [Receptors]
 *   is not a handler class, and passes.
 * @throws MisplacedReceptorError If the class has misplaced receptors.
 */
internal fun checkReceptorPlacement(cls: Class<*>) {
    val baseClass = cls.kindBaseClass() ?: return
    val classReference = Diags.backtick(cls.name)
    val problems = cls.typesBelow(baseClass)
        .flatMap { it.declaredMethods.asSequence() }
        .filterNot { it.isBridge }
        .flatMap { method -> method.receptorAnnotations().map { method to it } }
        .mapNotNull { (method, annotation) ->
            val reference = Diags.backtick(method.reference())
            val noun = method.declaringClass.methodNoun()
            when {
                !baseClass.reads(annotation) ->
                    unreadReceptor(baseClass, reference, annotation, noun)
                method.declaringClass != cls && !cls.overrides(method, annotation) ->
                    inheritedReceptor(
                        baseClass = baseClass,
                        method = reference,
                        annotation = annotation,
                        handlerClass = classReference,
                        noun = noun
                    )
                else -> null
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
 * Tells if this method comes from the source code, rather than from the compiler.
 */
private fun Method.isSource(): Boolean = !isBridge && !isSynthetic

/**
 * Obtains the receptor annotations of this method.
 */
private fun Method.receptorAnnotations(): List<Class<out Annotation>> =
    Receptors.all.filter { isAnnotationPresent(it) }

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
            !it.isSource() && it.name == method.name &&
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
        it.isSource() &&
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
@Suppress("UnstableApiUsage") // `TypeToken` is marked as "beta".
private fun Method.parameterTypesIn(subclass: Class<*>): List<Class<*>> {
    val type = TypeToken.of(subclass)
    return genericParameterTypes.map { type.resolveType(it).rawType }
}
