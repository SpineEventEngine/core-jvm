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


@file:JvmName("MisplacedReceptors")

package io.spine.server.model

import io.spine.core.Subscribe
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.event.React
import io.spine.string.withIndefiniteArticle

/**
 * Describes a method marked with a receptor annotation which the classes deriving from
 * the given base class do not call.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@Subscribe`,
 * but process managers do not subscribe to events, so the method would never be called.
 * Please use `@React` to handle events in a process manager.
 * ```
 *
 * @param baseClass The base class of the handler class, which declares [Receptors].
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 * @param annotation The receptor annotation of the method.
 * @param noun The word for the method: [MisplacedReceptorError.KOTLIN_NOUN] for Kotlin code,
 *   [MisplacedReceptorError.JAVA_NOUN] otherwise.
 * @throws IllegalArgumentException If the annotation is not one of
 *   [all the receptor annotations][Receptors.all], if the base class lists it,
 *   or if the base class does not declare [Receptors].
 */
public fun unreadReceptor(
    baseClass: Class<*>,
    method: String,
    annotation: Class<out Annotation>,
    noun: String = MisplacedReceptorError.JAVA_NOUN
): String {
    require(annotation in Receptors.all) {
        "`@${annotation.simpleName}` is not a receptor annotation."
    }
    val handler = handlerClassNoun(baseClass)
    require(!baseClass.reads(annotation)) {
        "The ${handler}s read `@${annotation.simpleName}`."
    }
    val used = "`@${annotation.simpleName}`"
    return "The $noun $method is annotated with $used, but ${handler}s" +
            " ${notReading(annotation)}, so the $noun would never be called." +
            baseClass.hintFor(annotation)
}

/**
 * Describes a method that a supertype of a handler class, a superclass or
 * an interface, declares with a receptor annotation which the base class of the handler
 * class lists.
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
 * The advice holds for a method that cannot be overridden, such as a `final`,
 * `private`, or `static` one.
 *
 * @param baseClass The base class of the handler class, which declares [Receptors].
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.BaseProcess.on(TaskDone)` ``.
 * @param annotation The receptor annotation of the method.
 * @param handlerClass The reference to the handler class, ready for the text,
 *   such as `` `com.acme.TaskProcess` ``.
 * @param noun The word for the method: [MisplacedReceptorError.KOTLIN_NOUN] for Kotlin code,
 *   [MisplacedReceptorError.JAVA_NOUN] otherwise.
 * @throws IllegalArgumentException If the base class does not list the annotation,
 *   or if the base class does not declare [Receptors].
 */
public fun inheritedReceptor(
    baseClass: Class<*>,
    method: String,
    annotation: Class<out Annotation>,
    handlerClass: String,
    noun: String = MisplacedReceptorError.JAVA_NOUN
): String {
    require(baseClass.reads(annotation)) {
        "The ${handlerClassNoun(baseClass)}s do not read `@${annotation.simpleName}`."
    }
    val used = "`@${annotation.simpleName}`"
    return "The $noun $method is annotated with $used, but it is declared in a supertype" +
            " of $handlerClass, and only the receptors declared in the class itself" +
            " are called. Override the $noun in $handlerClass, or move it there if it" +
            " cannot be overridden, and annotate it with $used."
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
 * this base class lists. For [Assign], it is the first of [commandReceptors].
 * There is no hint for [Command].
 */
private fun Class<*>.hintFor(annotation: Class<out Annotation>): String {
    val (candidates, messages) = when (annotation) {
        Subscribe::class.java, React::class.java -> eventReceptors to "events"
        Assign::class.java -> commandReceptors to "commands"
        else -> emptyList<Class<out Annotation>>() to ""
    }
    val receptor = candidates.firstOrNull { reads(it) }
    if (receptor == null) {
        return ""
    }
    return " Please use `@${receptor.simpleName}` to handle $messages" +
            " in ${handlerClassNoun(this).withIndefiniteArticle()}."
}

/**
 * Tells why the classes deriving from a base class never call the methods marked
 * with the given annotation, when the base class does not list it.
 *
 * The text for [Assign] does not say "do not handle commands",
 * as commanders handle commands with [Command].
 */
private fun notReading(annotation: Class<out Annotation>): String =
    when (annotation) {
        Subscribe::class.java -> "do not subscribe to events"
        React::class.java -> "do not react to events"
        Assign::class.java -> "are not command assignees"
        Command::class.java -> "do not generate commands"
        else -> error("`@${annotation.simpleName}` is not a receptor annotation.")
    }
