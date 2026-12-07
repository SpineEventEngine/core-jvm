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


@file:JvmName("ReceptingClasses")

package io.spine.server.model

import io.spine.string.camelCaseWords

/**
 * The word which starts the names of abstract base classes, but not the nouns
 * for the classes deriving from them.
 */
private const val ABSTRACT: String = "Abstract"

/**
 * Obtains the base class of this recepting class: the nearest class, starting with
 * this one, which declares [Receptors].
 *
 * @return the base class, or `null` if this class is not a recepting class.
 */
internal fun Class<*>.receptingBaseClass(): Class<*>? =
    generateSequence(this) { it.superclass }
        .firstOrNull { it.getDeclaredAnnotation(Receptors::class.java) != null }

/**
 * Obtains the noun for the recepting classes which derive from the given base class.
 *
 * The noun is made of the words of the simple name of the base class, in lower case,
 * without the word "Abstract" at the start. For example, it is "process manager"
 * for `ProcessManager`, and "event reactor" for `AbstractEventReactor`.
 *
 * @param baseClass The base class of the recepting classes, which declares [Receptors].
 * @throws IllegalArgumentException If the class does not declare [Receptors].
 */
public fun receptingClassNoun(baseClass: Class<*>): String {
    requireBaseClass(baseClass)
    val words = baseClass.simpleName.camelCaseWords()
    val nounWords = if (words.firstOrNull() == ABSTRACT) words.drop(1) else words
    return nounWords.joinToString(separator = " ") { it.lowercase() }
}

/**
 * Tells if the classes deriving from this base class call the methods marked
 * with the given annotation.
 *
 * @throws IllegalArgumentException If this class does not declare [Receptors].
 */
internal fun Class<*>.reads(annotation: Class<out Annotation>): Boolean =
    requireBaseClass(this).value.any { it.java == annotation }

/**
 * Obtains the [Receptors] which the given class declares.
 *
 * @throws IllegalArgumentException If the class does not declare [Receptors].
 */
private fun requireBaseClass(cls: Class<*>): Receptors =
    requireNotNull(cls.getDeclaredAnnotation(Receptors::class.java)) {
        "The class `${cls.name}` does not declare `@${Receptors::class.java.simpleName}`."
    }

/**
 * Obtains the word for the methods declared in this class: [Receptors.KOTLIN_NOUN]
 * if the class comes from Kotlin code, and [Receptors.JAVA_NOUN] otherwise.
 *
 * The Kotlin compiler marks the classes it generates with [Metadata].
 */
internal fun Class<*>.methodNoun(): String =
    if (isAnnotationPresent(Metadata::class.java)) {
        Receptors.KOTLIN_NOUN
    } else {
        Receptors.JAVA_NOUN
    }
