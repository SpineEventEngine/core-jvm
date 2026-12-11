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

import io.spine.server.command.DoNothing
import io.spine.server.event.NoReaction
import io.spine.string.Diags
import java.io.Serial
import java.lang.reflect.Method

/**
 * Thrown when a receptor returns one of the deprecated signal types of
 * `spine.server.model`, by itself or as a type argument of its return type,
 * such as `Just<Nothing>` or `Optional<Nothing>`.
 *
 * The runtime and the compile-time checks of the CoreJvm Compiler describe such
 * a receptor with the same [deprecatedResult] text.
 *
 * The compile-time check can be suppressed for a method with [SUPPRESSION_ID].
 *
 * @param method The receptor.
 * @param type The deprecated type the receptor returns.
 */
public class DeprecatedResultError internal constructor(
    method: Method,
    type: Class<*>
) : ModelError(
    deprecatedResult(
        method = Diags.backtick(method.reference()),
        type = type.name,
        noun = MethodNoun.of(method.declaringClass)
    )
) {

    /**
     * Provides the definitions which the runtime and the compile-time checks share.
     */
    public companion object {

        /**
         * The qualified names of the deprecated signal types, each mapped to
         * the qualified name of the type to use instead.
         *
         * The names of the deprecated types are given as text, so that this map
         * outlives the types.
         */
        public val replacements: Map<String, String> = mapOf(
            "io.spine.server.model.Nothing" to NoReaction::class.java.name,
            "io.spine.server.model.DoNothing" to DoNothing::class.java.name
        )

        /**
         * The ID of the suppression which turns off the compile-time check
         * of deprecated results for a method.
         *
         * It is `@Suppress("DeprecatedReceptorResult")` in Kotlin and
         * `@SuppressWarnings("DeprecatedReceptorResult")` in Java. It applies to
         * a method only, never to a whole class. The runtime ignores it, so a receptor
         * returning a deprecated type is rejected anyway. The suppression allows
         * compiling such receptors for tests.
         */
        public const val SUPPRESSION_ID: String = "DeprecatedReceptorResult"

        @Serial
        private const val serialVersionUID: Long = 0L
    }
}
