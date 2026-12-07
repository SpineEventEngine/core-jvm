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
 * The positions between two words of a camel-case text.
 *
 * A word starts with an upper-case letter that follows a lower-case letter or a digit,
 * or with the last upper-case letter of an acronym followed by a lower-case letter.
 */
private val camelCaseBoundary = Regex(
    "(?<=[\\p{Ll}\\p{Nd}])(?=\\p{Lu})" +
            "|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})"
)

/**
 * Splits this camel-case text into its words, keeping their case.
 *
 * For example, `"ProcessManager"` gives `["Process", "Manager"]`, `"lowerCamelCase"`
 * gives `["lower", "Camel", "Case"]`, and `"HTTPServer"` gives `["HTTP", "Server"]`.
 * An empty text gives no words.
 */
internal fun CharSequence.camelCaseWords(): List<String> =
    if (isEmpty()) {
        emptyList()
    } else {
        split(camelCaseBoundary)
    }
