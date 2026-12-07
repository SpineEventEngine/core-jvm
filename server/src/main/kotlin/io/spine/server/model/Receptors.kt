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
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.event.React
import java.lang.annotation.Inherited
import kotlin.reflect.KClass

/**
 * Lists the annotations of the receptors that the classes derived from
 * the annotated class call.
 *
 * The framework marks the base classes of handlers with this annotation, such as
 * [Aggregate][io.spine.server.aggregate.Aggregate] or
 * [ProcessManager][io.spine.server.procman.ProcessManager]. A class deriving from such
 * a base class is a handler class, or a recepting class. The noun for such classes comes
 * from the name of the base class, such as "process manager". See [receptingClassNoun].
 *
 * The base class of a handler class is the nearest class in its hierarchy, starting with
 * the handler class itself, which declares this annotation. Application classes should
 * not declare it: the annotation tells the checks below which receptors a class calls,
 * but does not change which receptors the framework calls.
 *
 * A handler class calls only the methods it declares itself and only if they carry
 * the receptor annotations its base class lists. Any other method annotated with
 * [Assign], [Command], [React], or [Subscribe] would never be called. So, for a handler
 * class `C`, such a method is misplaced if:
 *
 *  1. The base class of `C` does not list its annotation, whichever type in the hierarchy
 *     of `C` declares the method. See [unreadReceptor].
 *  2. A supertype of `C` declares the method with an annotation that the base class of `C`
 *     lists, and `C` declares no method that overrides it and carries the same annotation.
 *     A `private` or a `static` method cannot be overridden, so it is always misplaced.
 *     A method marked with [ContractFor][io.spine.core.ContractFor] is no exception.
 *     See [inheritedReceptor].
 *
 * The hierarchy of `C` here is `C` itself, its superclasses below its base class, and
 * the interfaces these classes implement, directly or through other interfaces.
 *
 * The runtime rejects a handler class with misplaced receptors when it builds a model
 * of the class: each [ModelClass] checks the class it describes. The CoreJvm Compiler
 * checks the same rules when it compiles the class, and reports them with the same
 * wording. Each check gives the references to methods and classes in its own format.
 *
 * @property value The annotations of the receptors that the classes deriving from
 *   the annotated class call.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Inherited
public annotation class Receptors(
    vararg val value: KClass<out Annotation>
) {

    /**
     * Provides the definitions common for all handler classes.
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
        public val all: Set<Class<out Annotation>> = ImmutableSet.of(
            Assign::class.java,
            Command::class.java,
            React::class.java,
            Subscribe::class.java
        )
    }
}
