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

@file:JvmName("CharSequences")

package io.spine.server.model

// TODO:2026-12-04:alexander.yevsyukov: Move these functions to `io.spine.string`
//  of `base-libraries`, next to `String.pluralize()`, and make them `public`.

/**
 * The letters with which a noun phrase taking "an" starts.
 */
private const val VOWELS = "aeiou"

/**
 * Obtains the English indefinite article for this noun phrase.
 *
 * The article is "an" if the phrase starts with a vowel letter, and "a" otherwise.
 * For example, it is "an" for "event reactor", and "a" for "process manager".
 * Anything before the first letter, such as a backtick or the `@` sign, is skipped,
 * so the article is "an" for "`@Assign` method" too. The case of the letter does not
 * matter. A phrase without letters takes "a".
 *
 * English chooses the article by the first sound, not by the first letter.
 * So, the article is wrong for a phrase which starts with a vowel sound spelled with
 * a consonant letter, such as "hour" or "MVP", or with a consonant sound spelled with
 * a vowel letter, such as "user" or "one". Please write the article for such phrases
 * by hand.
 *
 * @see withIndefiniteArticle
 */
internal fun CharSequence.indefiniteArticle(): String {
    val letter = firstOrNull { it.isLetter() }?.lowercaseChar()
    return if (letter != null && letter in VOWELS) "an" else "a"
}

/**
 * Prefixes this noun phrase with its [indefinite article][indefiniteArticle].
 *
 * For example, "process manager" becomes "a process manager", and "event reactor"
 * becomes "an event reactor".
 */
internal fun CharSequence.withIndefiniteArticle(): String = "${indefiniteArticle()} $this"
