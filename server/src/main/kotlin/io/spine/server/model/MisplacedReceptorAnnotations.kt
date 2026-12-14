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

@file:JvmName("MisplacedReceptorAnnotations")

package io.spine.server.model

import io.spine.core.Subscribe
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.event.React
import io.spine.string.withIndefiniteArticle

/**
 * Describes a method marked with several receptor annotations.
 *
 * Each receptor annotation tells which messages a method handles and what it produces
 * in response, so a method can have only one of them.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@React` and
 * `@Subscribe`, but a method can have only one receptor annotation. Please keep
 * the annotation that matches what the method accepts and returns.
 * ```
 *
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 * @param annotations The receptor annotations of the method. The text lists them
 *   in the order of [Receptors.all].
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If there are fewer than two different annotations,
 *   or if one of them is not one of [all the receptor annotations][Receptors.all].
 */
public fun severalReceptorAnnotations(
    method: String,
    annotations: Collection<Class<out Annotation>>,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    annotations.forEach(::requireReceptor)
    val used = Receptors.all
        .filter { it in annotations }
        .map { "`@${it.simpleName}`" }
    require(used.size > 1) {
        "The $noun $method must have several receptor annotations. Encountered: $used."
    }
    val separator = if (used.size == 2) " and " else ", and "
    val list = used.dropLast(1).joinToString() + separator + used.last()
    return "The $noun $method is annotated with $list, but a $noun can have only one" +
            " receptor annotation. Please keep the annotation that matches what the $noun" +
            " accepts and returns."
}

/**
 * Describes a receptor whose annotation the given base class does not support.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@Subscribe`,
 * but process managers do not subscribe to events. Please use `@React` to handle events
 * in a process manager.
 * ```
 *
 * @param baseClass The base class of the handler class, which declares [Receptors].
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 * @param annotation The receptor annotation of the method.
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If the annotation is not one of
 *   [all the receptor annotations][Receptors.all], if the base class supports it,
 *   or if the base class does not declare [Receptors].
 */
public fun unsupportedReceptorAnnotation(
    baseClass: Class<*>,
    method: String,
    annotation: Class<out Annotation>,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    requireReceptor(annotation)
    val handler = handlerClassNoun(baseClass)
    require(!baseClass.supports(annotation)) {
        "The ${handler}s support `@${annotation.simpleName}`."
    }
    val used = "`@${annotation.simpleName}`"
    return "The $noun $method is annotated with $used, but ${handler}s" +
            " ${notSupporting(annotation)}." + baseClass.hintFor(annotation)
}

/**
 * Describes a method that a concrete superclass of a handler class declares with
 * a receptor annotation which the base class of the handler class supports, and which
 * the handler class does not override with the same annotation.
 *
 * A method of an abstract class or an interface is described by
 * [receptorAnnotationInAbstractType] instead.
 *
 * For example:
 * ```
 * The method `com.acme.BaseProcess.on(TaskDone)` is annotated with `@React`,
 * but it is declared in a supertype of `com.acme.TaskProcess`, and only
 * the receptors declared in the class itself are called. Override the method in
 * `com.acme.TaskProcess`, or move it there if it cannot be overridden, and annotate
 * it with `@React`.
 * ```
 *
 * The advice holds for a method that cannot be overridden, such as a `final`
 * or a `private` one.
 *
 * @param baseClass The base class of the handler class, which declares [Receptors].
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.BaseProcess.on(TaskDone)` ``.
 * @param annotation The receptor annotation of the method.
 * @param handlerClass The reference to the handler class, ready for the text,
 *   such as `` `com.acme.TaskProcess` ``.
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If the base class does not support the annotation,
 *   or if the base class does not declare [Receptors].
 */
public fun inheritedReceptorAnnotation(
    baseClass: Class<*>,
    method: String,
    annotation: Class<out Annotation>,
    handlerClass: String,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    require(baseClass.supports(annotation)) {
        "The ${handlerClassNoun(baseClass)}s do not support `@${annotation.simpleName}`."
    }
    val used = "`@${annotation.simpleName}`"
    return "The $noun $method is annotated with $used, but it is declared in a supertype" +
            " of $handlerClass, and only the receptors declared in the class itself" +
            " are called. Override the $noun in $handlerClass, or move it there if it" +
            " cannot be overridden, and annotate it with $used."
}

/**
 * Describes a method that an abstract class or an interface declares with a receptor
 * annotation.
 *
 * A handler class calls only the receptors it declares itself, so such a method is
 * never called, whether a handler class overrides it or not. A supertype which fixes
 * the signature of the receptors of its subclasses marks the method with
 * [ContractFor][io.spine.core.ContractFor] instead.
 *
 * For example, for [MethodNoun.KOTLIN]:
 * ```
 * The function `com.acme.BaseProcess.on(TaskDone)` is annotated with `@React`, but it is
 * declared in the abstract class `com.acme.BaseProcess`, and only the receptors declared
 * in a concrete handler class are called. Please move the receptor to the concrete class,
 * or, if the subclasses override the function, mark it with
 * `@ContractFor(handler = React::class)` instead of `@React` and annotate the overrides
 * with `@React`.
 * ```
 *
 * The advice to use `ContractFor` is conditional, as it does not apply to a method which
 * cannot be overridden, such as a `final` or a `private` one.
 *
 * For [MethodNoun.JAVA], the advice refers to the annotation class as `React.class`.
 *
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.BaseProcess.on(TaskDone)` ``.
 * @param annotation The receptor annotation of the method.
 * @param supertype The reference to the abstract class or the interface which declares
 *   the method, ready for the text, such as `` `com.acme.BaseProcess` ``.
 * @param kind The kind of the type which declares the method.
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If the annotation is not one of
 *   [all the receptor annotations][Receptors.all].
 */
public fun receptorAnnotationInAbstractType(
    method: String,
    annotation: Class<out Annotation>,
    supertype: String,
    kind: AbstractTypeKind,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    requireReceptor(annotation)
    val name = annotation.simpleName
    val used = "`@$name`"
    val handler = when (noun) {
        MethodNoun.JAVA -> "$name.class"
        MethodNoun.KOTLIN -> "$name::class"
    }
    return "The $noun $method is annotated with $used, but it is declared in the $kind" +
            " $supertype, and only the receptors declared in a concrete handler class" +
            " are called. Please move the receptor to the concrete class, or, if" +
            " the subclasses override the $noun, mark it with" +
            " `@ContractFor(handler = $handler)` instead of $used and annotate" +
            " the overrides with $used."
}

/**
 * Describes a static method marked with a receptor annotation.
 *
 * Receptors are instance methods. A Kotlin function annotated with [JvmStatic] is
 * compiled to a static method of the class which declares it, or, for a function of
 * a companion object, of the enclosing class. Such a static method carries the same
 * annotations, so a function of a companion object is described as one of
 * the enclosing class.
 *
 * For example, for [MethodNoun.JAVA]:
 * ```
 * The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@React`, but it is
 * static, and only instance methods can be receptors. Please remove the `static` modifier.
 * ```
 *
 * For [MethodNoun.KOTLIN], the advice is to declare the function in the class
 * without `@JvmStatic`.
 *
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskAdded)` ``. For a function of a companion
 *   object, it is the reference to the static method of the enclosing class.
 * @param annotation The receptor annotation of the method.
 * @param noun The word for the method: [MethodNoun.KOTLIN] for Kotlin code,
 *   [MethodNoun.JAVA] otherwise.
 * @throws IllegalArgumentException If the annotation is not one of
 *   [all the receptor annotations][Receptors.all].
 */
public fun receptorAnnotationOnStatic(
    method: String,
    annotation: Class<out Annotation>,
    noun: MethodNoun = MethodNoun.JAVA
): String {
    requireReceptor(annotation)
    val advice = when (noun) {
        MethodNoun.JAVA -> "Please remove the `static` modifier."
        MethodNoun.KOTLIN -> "Please declare it in the class without `@JvmStatic`."
    }
    return "The $noun $method is annotated with `@${annotation.simpleName}`, but it is" +
            " static, and only instance ${noun}s can be receptors. $advice"
}

/**
 * Describes an accessor of a Kotlin property marked with a receptor annotation
 * through the `@get:` or `@set:` use-site target.
 *
 * For example, for a setter:
 * ```
 * The setter of the property `com.acme.TaskProcess.lastStatus` is annotated with
 * `@React`, but property accessors cannot be receptors. Please annotate a function
 * with `@React` instead.
 * ```
 *
 * @param property The reference to the property, ready for the text,
 *   such as `` `com.acme.TaskProcess.lastStatus` ``.
 * @param annotation The receptor annotation of the accessor.
 * @param accessor The accessor of the property which carries the annotation.
 * @throws IllegalArgumentException If the annotation is not one of
 *   [all the receptor annotations][Receptors.all].
 */
public fun receptorAnnotationOnAccessor(
    property: String,
    annotation: Class<out Annotation>,
    accessor: PropertyAccessor
): String {
    requireReceptor(annotation)
    val used = "`@${annotation.simpleName}`"
    return "The $accessor of the property $property is annotated with $used," +
            " but property accessors cannot be receptors. Please annotate a function" +
            " with $used instead."
}

/**
 * Ensures that the given annotation is one of [all the receptor annotations][Receptors.all].
 */
private fun requireReceptor(annotation: Class<out Annotation>) {
    require(annotation in Receptors.all) {
        "`@${annotation.simpleName}` is not a receptor annotation."
    }
}

/**
 * The annotations of the receptors that handle events, in the order of preference
 * for a hint.
 *
 * [Command] comes last: a receptor marked with it reacts to an event only by
 * generating commands.
 */
private val eventReceptors: List<Class<out Annotation>> = listOf(
    React::class.java,
    Subscribe::class.java,
    Command::class.java
)

/**
 * The annotations of the receptors that handle commands, in the order of preference
 * for a hint.
 */
private val commandReceptors: List<Class<out Annotation>> = listOf(
    Assign::class.java,
    Command::class.java
)

/**
 * Suggests the annotation which the classes deriving from this base class call
 * instead of the given one, if there is such an annotation.
 *
 * For an annotation of event receptors, it is the first of [eventReceptors] that
 * this base class supports. For [Assign], it is the first of [commandReceptors].
 * There is no hint for [Command].
 */
private fun Class<*>.hintFor(annotation: Class<out Annotation>): String {
    val (candidates, messages) = when (annotation) {
        Subscribe::class.java, React::class.java -> eventReceptors to "events"
        Assign::class.java -> commandReceptors to "commands"
        else -> emptyList<Class<out Annotation>>() to ""
    }
    val receptor = candidates.firstOrNull { supports(it) }
    if (receptor == null) {
        return ""
    }
    return " Please use `@${receptor.simpleName}` to handle $messages" +
            " in ${handlerClassNoun(this).withIndefiniteArticle()}."
}

/**
 * Tells why the classes deriving from a base class cannot have receptors marked
 * with the given annotation, when the base class does not support it.
 *
 * The text for [Assign] does not say "do not handle commands",
 * as commanders handle commands with [Command].
 */
private fun notSupporting(annotation: Class<out Annotation>): String =
    when (annotation) {
        Subscribe::class.java -> "do not subscribe to events"
        React::class.java -> "do not react to events"
        Assign::class.java -> "are not command assignees"
        Command::class.java -> "do not generate commands"
        else -> error("`@${annotation.simpleName}` is not a receptor annotation.")
    }
