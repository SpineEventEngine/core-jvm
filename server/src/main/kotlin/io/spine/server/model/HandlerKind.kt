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

@file:JvmName("HandlerKinds")

package io.spine.server.model

import com.google.common.collect.ImmutableSet
import io.spine.core.Subscribe
import io.spine.server.aggregate.model.AggregateClass
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.model.AssigneeClass
import io.spine.server.command.model.CommanderClass
import io.spine.server.event.React
import io.spine.server.event.model.EventReactorClass
import io.spine.server.event.model.EventSubscriberClass
import io.spine.server.procman.model.ProcessManagerClass
import io.spine.server.projection.model.ProjectionClass
import io.spine.string.withIndefiniteArticle
import java.lang.annotation.Inherited
import kotlin.reflect.KClass

/**
 * Declares the kind of handler classes which a model class describes,
 * with the receptor annotations the handler classes of the kind call.
 *
 * A handler class calls only the methods it declares itself and only if they carry
 * the receptor annotations of its kind. Any other method annotated with
 * [Assign], [Command], [React], or [Subscribe] would never be called. So, for a handler
 * class `C` of some kind, such a method is misplaced if:
 *
 *  1. The kind does not read its annotation, whichever type in the hierarchy of `C`
 *     declares the method. See [unreadReceptor].
 *  2. A supertype of `C` declares the method with an annotation that the kind reads,
 *     and `C` declares no method that overrides it and carries the same annotation.
 *     A `private` or a `static` method cannot be overridden, so it is always misplaced.
 *     A method marked with [ContractFor][io.spine.core.ContractFor] is no exception.
 *     See [inheritedReceptor].
 *
 * The hierarchy of `C` here is `C` itself, its superclasses up to the base class of
 * the kind, and the interfaces these classes implement, directly or through other
 * interfaces.
 *
 * The runtime rejects a handler class with misplaced receptors when it builds the model
 * of the class: [ModelClass] checks the handler classes of the kind it declares.
 * The subclasses of a model class inherit its kind. The CoreJvm Compiler checks
 * the same rules when it compiles the class, and reports them with the same wording.
 * Each check gives the references to methods and classes in its own format.
 * See [HandlerKind.all] for the kinds both checks know.
 *
 * @property name The name of the kind for diagnostic messages, such as "process manager".
 * @property baseClass The class from which all the classes of the kind derive.
 * @property receptors The annotations of the receptors that the classes of the kind call.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Inherited
public annotation class HandlerKind(
    val name: String,
    val baseClass: KClass<*>,
    val receptors: Array<KClass<out Annotation>>
) {

    /**
     * Provides the common definitions for all the kinds.
     */
    public companion object {

        /**
         * The ID of the suppression which turns off the compile-time check
         * of misplaced receptors for a method or a class.
         *
         * It is `@Suppress("MisplacedReceptor")` in Kotlin and
         * `@SuppressWarnings("MisplacedReceptor")` in Java. The runtime ignores it,
         * so a class with a misplaced receptor is rejected anyway. The suppression
         * allows compiling such classes for tests.
         */
        public const val SUPPRESSION_ID: String = "MisplacedReceptor"

        /**
         * The word for a method declared in Java code, to pass as the `noun` of the texts.
         */
        public const val JAVA_NOUN: String = "method"

        /**
         * The word for a method declared in Kotlin code, to pass as the `noun` of the texts.
         *
         * Kotlin calls methods functions.
         */
        public const val KOTLIN_NOUN: String = "function"

        /**
         * All the annotations that mark receptors.
         *
         * The set is immutable for Java callers too.
         */
        public val receptorAnnotations: Set<Class<out Annotation>> = ImmutableSet.of(
            Assign::class.java,
            Command::class.java,
            React::class.java,
            Subscribe::class.java
        )

        /**
         * All the kinds of handler classes, as their model classes declare them.
         *
         * The base classes of the kinds do not derive from one another, so a handler class
         * is of one kind at most.
         *
         * The compile-time check of misplaced receptors knows only the kinds listed here.
         * So, the model class of a new kind of handler classes should be added here.
         *
         * The kinds are read on the first access. Reading them loads the model classes,
         * but does not initialize them. The runtime check does not use this list,
         * as each model class reads its own kind.
         */
        public val all: List<HandlerKind> by lazy {
            listOf(
                AggregateClass::class.java,
                ProcessManagerClass::class.java,
                ProjectionClass::class.java,
                EventReactorClass::class.java,
                EventSubscriberClass::class.java,
                AssigneeClass::class.java,
                CommanderClass::class.java
            ).map { it.handlerKind() }
        }
    }
}

/**
 * Tells if the classes of this kind call the methods marked with the given annotation.
 */
internal fun HandlerKind.reads(annotation: Class<out Annotation>): Boolean =
    receptors.any { it.java == annotation }

/**
 * Obtains the word for the methods declared in this class: [HandlerKind.KOTLIN_NOUN]
 * if the class comes from Kotlin code, and [HandlerKind.JAVA_NOUN] otherwise.
 *
 * The Kotlin compiler marks the classes it generates with [Metadata].
 */
internal fun Class<*>.methodNoun(): String =
    if (isAnnotationPresent(Metadata::class.java)) {
        HandlerKind.KOTLIN_NOUN
    } else {
        HandlerKind.JAVA_NOUN
    }

/**
 * Obtains the kind of handler classes which this model class declares.
 *
 * @throws IllegalStateException If the class is not annotated with [HandlerKind].
 */
internal fun Class<*>.handlerKind(): HandlerKind =
    checkNotNull(getAnnotation(HandlerKind::class.java)) {
        "The model class `$name` is not annotated with `@${HandlerKind::class.java.simpleName}`."
    }

/**
 * Describes a method marked with a receptor annotation which this kind does not read.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@Subscribe`,
 * but process managers do not subscribe to events, so the method would never be called.
 * Please use `@React` to handle events in a process manager.
 * ```
 *
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.TaskProcess.on(TaskAdded)` ``.
 * @param annotation The receptor annotation of the method.
 * @param noun The word for the method: [HandlerKind.KOTLIN_NOUN] for Kotlin code,
 *   [HandlerKind.JAVA_NOUN] otherwise.
 * @throws IllegalArgumentException If the annotation is not one of
 *   the [receptor annotations][HandlerKind.receptorAnnotations], or if this kind reads it.
 */
public fun HandlerKind.unreadReceptor(
    method: String,
    annotation: Class<out Annotation>,
    noun: String = HandlerKind.JAVA_NOUN
): String {
    require(annotation in HandlerKind.receptorAnnotations) {
        "`@${annotation.simpleName}` is not a receptor annotation."
    }
    require(!reads(annotation)) {
        "The ${name}s read `@${annotation.simpleName}`."
    }
    val used = "`@${annotation.simpleName}`"
    return "The $noun $method is annotated with $used, but ${name}s" +
            " ${notReading(annotation)}, so the $noun would never be called." +
            hintFor(annotation)
}

/**
 * Describes a method that a supertype of a handler class, a superclass or
 * an interface, declares with a receptor annotation which this kind reads.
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
 * @param method The reference to the method, ready for the text,
 *   such as `` `com.acme.BaseProcess.on(TaskDone)` ``.
 * @param annotation The receptor annotation of the method.
 * @param handlerClass The reference to the handler class, ready for the text,
 *   such as `` `com.acme.TaskProcess` ``.
 * @param noun The word for the method: [HandlerKind.KOTLIN_NOUN] for Kotlin code,
 *   [HandlerKind.JAVA_NOUN] otherwise.
 * @throws IllegalArgumentException If this kind does not read the annotation.
 */
public fun HandlerKind.inheritedReceptor(
    method: String,
    annotation: Class<out Annotation>,
    handlerClass: String,
    noun: String = HandlerKind.JAVA_NOUN
): String {
    require(reads(annotation)) {
        "The ${name}s do not read `@${annotation.simpleName}`."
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
 * Suggests the annotation which this kind reads instead of the given one,
 * if there is such an annotation.
 *
 * For an annotation of event receptors, it is the first of [eventReceptors] that
 * this kind reads. For [Assign], it is the first of [commandReceptors].
 * There is no hint for [Command].
 */
private fun HandlerKind.hintFor(annotation: Class<out Annotation>): String {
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
            " in ${name.withIndefiniteArticle()}."
}

/**
 * Tells why the classes of a kind never call the methods marked
 * with the given annotation.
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
