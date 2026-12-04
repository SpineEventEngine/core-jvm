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

package io.spine.server.model

import com.google.common.collect.ImmutableSet
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection

/**
 * A kind of classes that handle messages, with the receptor annotations
 * the classes of the kind read.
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
 * The base classes of the kinds do not derive from one another, so a class is
 * of one kind at most. See [of].
 *
 * The runtime rejects a handler class with misplaced receptors when it builds the model
 * of the class. The CoreJvm Compiler checks the same rules when it compiles the class,
 * and reports them with the same wording. Each check gives the references to methods
 * and classes in its own format.
 *
 * @property baseClass The class from which all the classes of the kind derive.
 * @property receptors The annotations of the receptors that the classes of the kind call.
 */
public enum class HandlerKind(
    public val baseClass: Class<*>,
    public val receptors: Set<Class<out Annotation>>,

    /**
     * The annotation of the receptors that handle events,
     * or `null` if the classes of the kind do not handle events.
     */
    private val eventReceptor: Class<out Annotation>?,

    /**
     * The annotation of the receptors that handle commands,
     * or `null` if the classes of the kind do not handle commands.
     */
    private val commandReceptor: Class<out Annotation>?
) {

    /**
     * Aggregates handle commands with [Assign] and react to events with [React].
     */
    AGGREGATE(
        baseClass = Aggregate::class.java,
        receptors = annotations(Assign::class.java, React::class.java),
        eventReceptor = React::class.java,
        commandReceptor = Assign::class.java
    ),

    /**
     * Process managers handle commands with [Assign], react to events with [React],
     * and generate commands with [Command].
     */
    PROCESS_MANAGER(
        baseClass = ProcessManager::class.java,
        receptors = annotations(Assign::class.java, React::class.java, Command::class.java),
        eventReceptor = React::class.java,
        commandReceptor = Assign::class.java
    ),

    /**
     * Projections subscribe to events with [Subscribe].
     */
    PROJECTION(
        baseClass = Projection::class.java,
        receptors = annotations(Subscribe::class.java),
        eventReceptor = Subscribe::class.java,
        commandReceptor = null
    ),

    /**
     * Event reactors react to events with [React].
     */
    EVENT_REACTOR(
        baseClass = AbstractEventReactor::class.java,
        receptors = annotations(React::class.java),
        eventReceptor = React::class.java,
        commandReceptor = null
    ),

    /**
     * Event subscribers subscribe to events with [Subscribe].
     */
    EVENT_SUBSCRIBER(
        baseClass = AbstractSubscriber::class.java,
        receptors = annotations(Subscribe::class.java),
        eventReceptor = Subscribe::class.java,
        commandReceptor = null
    ),

    /**
     * Command assignees handle commands with [Assign].
     */
    COMMAND_ASSIGNEE(
        baseClass = AbstractAssignee::class.java,
        receptors = annotations(Assign::class.java),
        eventReceptor = null,
        commandReceptor = Assign::class.java
    ),

    /**
     * Commanders generate commands with [Command], in response to commands or to events.
     */
    COMMANDER(
        baseClass = AbstractCommander::class.java,
        receptors = annotations(Command::class.java),
        eventReceptor = Command::class.java,
        commandReceptor = Command::class.java
    );

    /**
     * The name of the kind for diagnostic messages, such as "process manager".
     */
    internal val displayName: String
        get() = name.lowercase().replace('_', ' ')

    /**
     * Tells if the classes of this kind call the methods marked with the given annotation.
     */
    internal fun reads(annotation: Class<out Annotation>): Boolean = annotation in receptors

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
     * @param noun The word for the method, such as "function" for Kotlin.
     * @throws IllegalArgumentException If the annotation is not one of
     *   the [receptorAnnotations], or if this kind reads it.
     */
    public fun unreadReceptor(
        method: String,
        annotation: Class<out Annotation>,
        noun: String = "method"
    ): String {
        require(annotation in receptorAnnotations) {
            "`@${annotation.simpleName}` is not a receptor annotation."
        }
        require(!reads(annotation)) {
            "The ${displayName}s read `@${annotation.simpleName}`."
        }
        val used = "`@${annotation.simpleName}`"
        return "The $noun $method is annotated with $used, but ${displayName}s" +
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
     * @param noun The word for the method, such as "function" for Kotlin.
     * @throws IllegalArgumentException If this kind does not read the annotation.
     */
    public fun inheritedReceptor(
        method: String,
        annotation: Class<out Annotation>,
        handlerClass: String,
        noun: String = "method"
    ): String {
        require(reads(annotation)) {
            "The ${displayName}s do not read `@${annotation.simpleName}`."
        }
        val used = "`@${annotation.simpleName}`"
        return "The $noun $method is annotated with $used, but it is declared in a supertype" +
                " of $handlerClass, and only the receptors declared in the class itself" +
                " are called. Override the $noun in $handlerClass, or move it there if it" +
                " cannot be overridden, and annotate it with $used."
    }

    /**
     * Suggests the annotation which this kind reads instead of the given one,
     * if there is such an annotation.
     */
    private fun hintFor(annotation: Class<out Annotation>): String {
        val (receptor, messages) = when (annotation) {
            Subscribe::class.java, React::class.java -> eventReceptor to "events"
            Assign::class.java -> commandReceptor to "commands"
            else -> null to ""
        }
        if (receptor == null) {
            return ""
        }
        val article = if (displayName.first() in VOWELS) "an" else "a"
        return " Please use `@${receptor.simpleName}` to handle $messages" +
                " in $article $displayName."
    }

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

        private const val VOWELS = "aeiou"

        /**
         * All the annotations that mark receptors.
         */
        public val receptorAnnotations: Set<Class<out Annotation>> = annotations(
            Assign::class.java,
            Command::class.java,
            React::class.java,
            Subscribe::class.java
        )

        /**
         * Obtains the kind of the given class.
         *
         * @return the kind whose base class is a superclass of the given one, or the class
         *   itself, or `null` if the class is not a handler class.
         */
        public fun of(cls: Class<*>): HandlerKind? =
            entries.firstOrNull { it.baseClass.isAssignableFrom(cls) }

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
    }
}

/**
 * Creates an immutable set of the given annotation types, in the given order.
 *
 * The set is immutable for Java callers too, so the rules of the kinds cannot be changed.
 */
private fun annotations(vararg types: Class<out Annotation>): Set<Class<out Annotation>> =
    ImmutableSet.copyOf(types)
