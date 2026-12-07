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

/**
 * The word for a method in diagnostics, which depends on the language of the code
 * declaring the method.
 *
 * @property word The word itself.
 */
public enum class MethodNoun(public val word: String) {

    /**
     * The word for a method declared in Java code.
     */
    JAVA("method"),

    /**
     * The word for a method declared in Kotlin code.
     *
     * Kotlin calls methods functions.
     */
    KOTLIN("function");

    /**
     * Returns the [word], so that the noun reads right in a text.
     */
    override fun toString(): String = word

    /**
     * Provides the noun for the methods of a class.
     */
    public companion object {

        /**
         * Obtains the noun for the methods declared in the given class.
         *
         * The Kotlin compiler marks the classes it generates with [Metadata].
         */
        @JvmStatic
        public fun of(cls: Class<*>): MethodNoun =
            if (cls.isAnnotationPresent(Metadata::class.java)) KOTLIN else JAVA
    }
}
