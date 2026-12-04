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
import java.lang.reflect.Modifier.isStatic

/**
 * Ensures that the given handler class has no misplaced receptors.
 *
 * Looks at the methods of the class, of its superclasses up to the base class of
 * the kind, and of the interfaces they implement, and applies the rules described
 * in [HandlerKind].
 *
 * @param cls The handler class to check.
 * @param kind The kind of the handler class.
 * @throws MisplacedReceptorError If the class has misplaced receptors.
 */
internal fun checkReceptorPlacement(cls: Class<*>, kind: HandlerKind) {
    val classReference = Diags.backtick(cls.name)
    val problems = cls.typesBelow(kind.baseClass)
        .flatMap { it.declaredMethods.asSequence() }
        .filter { it.isSource() }
        .flatMap { method -> method.receptorAnnotations().map { method to it } }
        .mapNotNull { (method, annotation) ->
            val reference = Diags.backtick(method.reference())
            when {
                !kind.reads(annotation) -> kind.unreadReceptor(reference, annotation)
                method.declaringClass != cls && !cls.overrides(method, annotation) ->
                    kind.inheritedReceptor(
                        method = reference,
                        annotation = annotation,
                        handlerClass = classReference
                    )
                else -> null
            }
        }
        .toList()
    if (problems.isNotEmpty()) {
        throw MisplacedReceptorError(handlerClass = cls, kind = kind, problems = problems)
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
    HandlerKind.receptorAnnotations.filter { isAnnotationPresent(it) }

/**
 * Tells if this class declares a method which overrides the given one
 * and carries the given annotation.
 *
 * The overriding method has the same name and the same parameter types as the given one,
 * once the type variables of its supertype are resolved for this class. For example,
 * `handle(C)` of `SingleCommandAssignee<C>` is overridden by `handle(MyCommand)` in
 * a class that extends `SingleCommandAssignee<MyCommand>`.
 */
private fun Class<*>.overrides(method: Method, annotation: Class<out Annotation>): Boolean {
    if (isPrivate(method.modifiers) || isStatic(method.modifiers)) {
        return false
    }
    val name = method.plainName()
    val parameterTypes = method.parameterTypesIn(this)
    return declaredMethods.any {
        it.isSource() &&
                it.isAnnotationPresent(annotation) &&
                it.plainName() == name &&
                it.parameterTypes.asList() == parameterTypes
    }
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

/**
 * Obtains the name of this method without the suffix that the Kotlin compiler adds
 * to the names of `internal` methods.
 *
 * An override may have a suffix that the overridden method does not have,
 * or the other way around, such as a `public` override of an `internal` method.
 */
private fun Method.plainName(): String = name.substringBefore('$')
