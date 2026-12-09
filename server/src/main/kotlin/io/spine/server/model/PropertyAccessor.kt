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
 * An accessor of a Kotlin property, as diagnostics name it.
 *
 * @property word The word for the accessor.
 */
public enum class PropertyAccessor(public val word: String) {

    /**
     * The accessor which reads the value of a property,
     * marked with the `@get:` use-site target.
     */
    GETTER("getter"),

    /**
     * The accessor which writes the value of a property,
     * marked with the `@set:` use-site target.
     */
    SETTER("setter");

    /**
     * Returns the [word], so that the accessor reads right in a text.
     */
    override fun toString(): String = word
}
