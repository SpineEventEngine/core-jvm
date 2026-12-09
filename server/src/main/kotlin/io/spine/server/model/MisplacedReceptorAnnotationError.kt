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

import io.spine.string.Diags
import io.spine.string.pluralize
import io.spine.string.withIndefiniteArticle
import java.io.Serial

/**
 * An error thrown when a handler class has methods marked with receptor annotations
 * that the class would never call.
 *
 * See [Receptors] for the rules which tell where a receptor belongs.
 *
 * The CoreJvm Compiler reports the same problems when it compiles a handler class, with
 * the same wording. Each check gives the references to methods and classes in its
 * own format.
 *
 * @param handlerClass The handler class.
 * @param baseClass The base class of the handler class, which declares [Receptors].
 * @param problems The descriptions of the misplaced receptors, one per method and
 *   annotation, as [unsupportedReceptorAnnotation], [receptorAnnotationOnStatic],
 *   [receptorAnnotationOnAccessor], and [inheritedReceptorAnnotation] give them.
 */
public class MisplacedReceptorAnnotationError internal constructor(
    handlerClass: Class<*>,
    baseClass: Class<*>,
    problems: Collection<String>
) : ModelError(messageOf(handlerClass, baseClass, problems)) {

    /**
     * Provides the definitions which the runtime and the compile-time checks share.
     */
    public companion object {

        /**
         * The ID of the suppression which turns off the compile-time check
         * of misplaced receptors for a method or a class.
         *
         * It is `@Suppress("MisplacedReceptorAnnotation")` in Kotlin and
         * `@SuppressWarnings("MisplacedReceptorAnnotation")` in Java. The runtime ignores it,
         * so a class with a misplaced receptor is rejected anyway. The suppression
         * allows compiling such classes for tests.
         */
        public const val SUPPRESSION_ID: String = "MisplacedReceptorAnnotation"

        @Serial
        private const val serialVersionUID: Long = 0L

        private fun messageOf(
            handlerClass: Class<*>,
            baseClass: Class<*>,
            problems: Collection<String>
        ): String {
            val type = Diags.backtick(handlerClass.name)
            val noun = MethodNoun.of(handlerClass).word
            val methods = if (problems.size == 1) {
                noun.withIndefiniteArticle()
            } else {
                noun.pluralize(problems.size)
            }
            val lines = problems.sorted().joinToString(separator = "") { "\n - $it" }
            return "The ${handlerClassNoun(baseClass)} class $type has $methods" +
                    " that would never be called:$lines"
        }
    }
}
