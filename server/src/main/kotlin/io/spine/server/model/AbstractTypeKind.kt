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
 * The kind of a type which cannot declare receptors, as diagnostics name it.
 *
 * A handler class calls only the receptors it declares itself, so receptors
 * of an abstract class or an interface are never called.
 *
 * @property words The name of the kind in a text.
 */
public enum class AbstractTypeKind(public val words: String) {

    /**
     * An abstract class.
     */
    ABSTRACT_CLASS("abstract class"),

    /**
     * An interface.
     */
    INTERFACE("interface");

    /**
     * Returns the [words], so that the kind reads right in a text.
     */
    override fun toString(): String = words
}
