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

import io.spine.string.Diags
import io.spine.type.sourceName
import java.lang.reflect.Method
import java.lang.reflect.Modifier.isAbstract
import java.lang.reflect.Modifier.isPrivate
import java.lang.reflect.Modifier.isProtected
import java.lang.reflect.Modifier.isPublic
import java.lang.reflect.Modifier.isStatic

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
 * An accessor of a property is reported once for each receptor annotation it has, as all
 * of them must be removed. Any other misplaced method is reported once, for the first
 * rule it breaks.
 *
 * @param cls The class to check. A class which derives from no class declaring [Receptors]
 *   is not a handler class, and passes.
 * @throws MisplacedReceptorAnnotationError If the class has misplaced receptors.
 */
internal fun checkReceptorPlacement(cls: Class<*>) {
    val baseClass = cls.handlerBaseClass() ?: return
    val types = cls.typesBelow(baseClass)
    val accessors by lazy {
        types.flatMap { it.propertyAccessors().entries.asSequence() }
            .associate { it.toPair() }
    }
    val problems = types
        .flatMap { it.declaredMethods.asSequence() }
        .filterNot { it.isBridge }
        .map { method -> method to method.receptorAnnotations() }
        .filter { (_, annotations) -> annotations.isNotEmpty() }
        .map { (method, annotations) ->
            accessors[method]?.let { (property, accessor) ->
                annotations.map {
                    receptorAnnotationOnAccessor(
                        property = property,
                        annotation = it,
                        accessor = accessor
                    )
                }
            } ?: listOfNotNull(
                cls.misplacementOf(
                    method = method,
                    annotations = annotations,
                    baseClass = baseClass
                )
            )
        }
        .filter { it.isNotEmpty() }
        .toList()
    if (problems.isNotEmpty()) {
        throw MisplacedReceptorAnnotationError(
            handlerClass = cls,
            baseClass = baseClass,
            problems = problems
        )
    }
}

/**
 * Describes the first rule which the given method breaks as a receptor of this class.
 *
 * @param method The method of this class or of its supertype, which is not an accessor
 *   of a property.
 * @param annotations The receptor annotations of the method, at least one.
 * @param baseClass The base class of this handler class.
 * @return the description, or `null` if the method breaks no rule.
 */
private fun Class<*>.misplacementOf(
    method: Method,
    annotations: List<Class<out Annotation>>,
    baseClass: Class<*>
): String? {
    val annotation = annotations.first()
    val noun = MethodNoun.of(method.declaringClass)
    return when {
        annotations.size > 1 ->
            severalReceptorAnnotations(
                method = method.quotedReference(),
                annotations = annotations,
                noun = noun
            )
        !baseClass.supports(annotation) ->
            unsupportedReceptorAnnotation(
                baseClass = baseClass,
                method = method.quotedReference(),
                annotation = annotation,
                noun = noun
            )
        isStatic(method.modifiers) ->
            receptorAnnotationOnStatic(
                method = method.quotedReference(),
                annotation = annotation,
                noun = noun
            )
        isAbstract(method.declaringClass.modifiers) ->
            method.inAbstractType(annotation, noun)
        method.declaringClass != this && !overrides(method, annotation) ->
            inheritedReceptorAnnotation(
                baseClass = baseClass,
                method = method.quotedReference(),
                annotation = annotation,
                handlerClass = Diags.backtick(sourceName()),
                noun = noun
            )
        else -> null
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
 * Describes this method, declared in an abstract class or an interface, as a misplaced
 * receptor marked with the given annotation.
 */
private fun Method.inAbstractType(annotation: Class<out Annotation>, noun: MethodNoun): String {
    val supertype = declaringClass
    val kind = if (supertype.isInterface) {
        AbstractTypeKind.INTERFACE
    } else {
        AbstractTypeKind.ABSTRACT_CLASS
    }
    return receptorAnnotationInAbstractType(
        method = quotedReference(),
        annotation = annotation,
        supertype = Diags.backtick(supertype.sourceName()),
        kind = kind,
        noun = noun
    )
}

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
 * For example, `on(E)` of `BaseProcess<E>` is overridden by `on(TaskDone)` in a class
 * that extends `BaseProcess<TaskDone>`.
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
