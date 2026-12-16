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

@file:JvmName("HandlerClasses")

package io.spine.server.model

import io.spine.string.camelCaseWords
import io.spine.type.sourceName

/**
 * The word which starts the names of abstract base classes, but not the nouns
 * for the classes deriving from them.
 */
private const val ABSTRACT: String = "Abstract"

/**
 * Obtains the base class of this handler class: the nearest class, starting with
 * this one, which declares [Receptors].
 *
 * @return the base class, or `null` if this class is not a handler class.
 */
internal fun Class<*>.handlerBaseClass(): Class<*>? =
    generateSequence(this) { it.superclass }
        .firstOrNull { it.getDeclaredAnnotation(Receptors::class.java) != null }

/**
 * Obtains the noun for the handler classes which derive from the given base class.
 *
 * The noun is made of the words of the simple name of the base class, in lower case,
 * without the word "Abstract" at the start. For example, it is "process manager"
 * for `ProcessManager`, and "event reactor" for `AbstractEventReactor`.
 *
 * @param baseClass The base class of the handler classes, which declares [Receptors].
 * @throws IllegalArgumentException If the class does not declare [Receptors].
 */
public fun handlerClassNoun(baseClass: Class<*>): String {
    requireBaseClass(baseClass)
    val words = baseClass.simpleName.camelCaseWords()
    val nounWords = if (words.firstOrNull() == ABSTRACT) words.drop(1) else words
    return nounWords.joinToString(separator = " ") { it.lowercase() }
}

/**
 * Tells if this base class supports the receptors marked with the given annotation,
 * that is, if it lists the annotation in [Receptors].
 *
 * The classes deriving from a base class call only the receptors it supports.
 *
 * @throws IllegalArgumentException If this class does not declare [Receptors].
 */
internal fun Class<*>.supports(annotation: Class<out Annotation>): Boolean =
    requireBaseClass(this).value.any { it.java == annotation }

/**
 * Obtains the [Receptors] which the given class declares.
 *
 * @throws IllegalArgumentException If the class does not declare [Receptors].
 */
private fun requireBaseClass(cls: Class<*>): Receptors =
    requireNotNull(cls.getDeclaredAnnotation(Receptors::class.java)) {
        "The class `${cls.sourceName()}` does not declare `@${Receptors::class.java.simpleName}`."
    }
