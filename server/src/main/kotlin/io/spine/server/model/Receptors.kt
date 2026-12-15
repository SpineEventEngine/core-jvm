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
 * a base class is a handler class.
 *
 * The base class of a handler class is the nearest class in its hierarchy, starting with
 * the handler class itself, which declares this annotation. Application classes should
 * not declare it: the annotation tells the checks below which receptors a class calls,
 * but does not change which receptors the framework calls.
 *
 * A receptor annotation tells which messages a method handles and what it produces
 * in response. So a method has at most one of the annotations [Assign], [Command], [React],
 * and [Subscribe].
 *
 * A handler class calls only the methods it declares itself and only if they carry
 * the receptor annotations its base class lists. So a receptor annotation belongs only on
 * a method of a concrete class.
 *
 * For a handler class `C`, a method with a receptor annotation is misplaced in the cases
 * below. They are checked in this order, and only the first one that applies to the method
 * is reported. It is reported once, except for an accessor of a property:
 *
 *  1. The method is an accessor of a Kotlin property, annotated through the `@get:` or
 *     `@set:` use-site target. An accessor cannot be a receptor, whatever annotation it has.
 *     So it is reported once for each of its receptor annotations, as all of them must
 *     be removed.
 *     An accessor of a [JvmStatic] property of a companion object is compiled to a `static`
 *     method of the enclosing class with the same annotations, so it is misplaced
 *     in that class.
 *  2. The method has several receptor annotations, whichever type in the hierarchy
 *     of `C` declares it.
 *  3. The base class of `C` does not list its annotation, whichever type in the hierarchy
 *     of `C` declares the method.
 *  4. The method is `static`. Receptors are instance methods. A function of a companion
 *     object annotated with [JvmStatic] is compiled to a `static` method of the enclosing
 *     class with the same annotations, so it is misplaced in that class. So is
 *     a [JvmStatic] function of a handler declared as an `object`.
 *  5. An abstract class or an interface in the hierarchy of `C` declares the method:
 *     `C` itself, if it is abstract, or a supertype of `C`, whether `C` overrides
 *     the method or not. The rule holds for abstract, `open`, and `final` methods alike,
 *     for the functions of Kotlin interfaces, and for the `default` methods of Java
 *     interfaces. A method marked with
 *     [ContractFor][io.spine.core.ContractFor] is no exception. A supertype fixes
 *     the signature of the receptors of its subclasses with `ContractFor` alone.
 *     The subclasses annotate the overrides with the receptor annotation.
 *  6. A concrete superclass of `C` declares the method with an annotation that the base
 *     class of `C` lists, and `C` declares no method that overrides it and carries
 *     the same annotation. A `private` method cannot be overridden, so it is always
 *     misplaced.
 *
 * The hierarchy of `C` here is `C` itself, its superclasses below its base class, and
 * the interfaces these classes implement, directly or through other interfaces.
 *
 * The runtime rejects a handler class with misplaced receptors when it builds a model
 * of the class: each [ModelClass] checks the class it describes, and throws
 * [MisplacedReceptorAnnotationError]. The CoreJvm Compiler checks the same rules when
 * it compiles the class.
 *
 * A receptor annotation must be used directly, not via a Kotlin type alias, such as
 * `typealias OnEvent = React`. The CoreJvm Compiler may fail to resolve such an alias,
 * for example, one that another annotation processor generates, and then reject
 * a valid class.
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
     * Provides the set of all receptor annotations.
     */
    public companion object {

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
