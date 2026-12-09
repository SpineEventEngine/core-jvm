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

@file:JvmName("SignatureTexts")

package io.spine.server.model

/**
 * Tells that the return type of a receptor does not match the rules of its annotation.
 *
 * @param annotation The simple name of the receptor annotation, such as `React`.
 */
public fun returnTypeMismatch(annotation: String): String =
    "The return type does not match the constraints set for `@$annotation`-annotated method."

/**
 * Tells that the parameters of a receptor do not match the rules of its annotation.
 *
 * @param annotation The simple name of the receptor annotation, such as `React`.
 */
public fun parametersMismatch(annotation: String): String =
    "Invalid parameter types." +
            " Please refer to the documentation of `@$annotation` for allowed types of parameters."

/**
 * Tells that a receptor has an access modifier other than the recommended ones.
 *
 * @param modifier The access modifier of the receptor, ready for the text.
 * @param recommended The recommended access modifiers, ready for the text.
 * @param annotation The simple name of the receptor annotation, such as `React`.
 */
public fun accessModifierMismatch(
    modifier: String,
    recommended: List<String>,
    annotation: String
): String =
    "The access modifier is $modifier." +
            " We recommend it to be one of: ${recommended.joinToString()}." +
            " Please refer to the documentation of `@$annotation` for details."

/**
 * Tells that a receptor declares exceptions which its annotation does not allow.
 *
 * @param thrown The qualified names of the declared exception classes.
 * @param allowed The qualified name of the only allowed exception class,
 *   or `null` if the receptor may not throw.
 */
public fun prohibitedException(thrown: List<String>, allowed: String?): String {
    val declared = "The method throws ${thrown.joinToString { "`$it`" }}."
    return if (allowed == null) {
        "$declared Throwing is not allowed for this kind of methods."
    } else {
        "$declared Only `$allowed` is allowed for this kind of methods."
    }
}

/**
 * Lists the issues of a receptor signature.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskDone)` is declared with an issue:
 *  - Error: Invalid parameter types. Please refer to the documentation of `@React` ...
 * ```
 *
 * @param method The reference to the method, such as `com.acme.TaskProcess.on(TaskDone)`.
 * @param errors The texts of the errors.
 * @param warnings The texts of the warnings.
 * @throws IllegalArgumentException If there are neither errors nor warnings.
 */
public fun signatureMismatch(
    method: String,
    errors: List<String>,
    warnings: List<String> = listOf()
): String {
    val count = errors.size + warnings.size
    require(count > 0) { "There must be at least one issue with the method `$method`." }
    val issues = if (count > 1) "issues" else "an issue"
    val lines = errors.map { " - Error: $it" } + warnings.map { " - Warning: $it" }
    return "The method `$method` is declared with $issues:" + System.lineSeparator() +
            lines.joinToString(System.lineSeparator())
}

/**
 * Tells that a class declares two receptors of the same message.
 *
 * @param cls The qualified name of the class.
 * @param params The parameters which the receptors share, ready for the text.
 * @param first The name of the first receptor.
 * @param second The name of the second receptor.
 */
public fun duplicateReceptors(
    cls: String,
    params: String,
    first: String,
    second: String
): String =
    "The `$cls` class defines more than one method with parameters `$params`." +
            " Methods encountered: `$first`, `$second`."

/**
 * Tells that two receptors of a class filter the same message type by different fields.
 *
 * @param cls The qualified name of the class.
 * @param first The first receptor, ready for the text.
 * @param second The second receptor, ready for the text.
 */
public fun filterClash(cls: String, first: String, second: String): String =
    "Handler class $cls declares methods $first and $second with clashing field filters." +
            System.lineSeparator() + "It's only allowed to filter by one field per message type."

/**
 * Tells that a receptor of the given kind declares an argument filter, which
 * the receptors of this kind cannot have.
 *
 * @param kind The kind of the receptor, such as `command accepting`.
 * @param method The receptor, ready for the text.
 */
public fun filteredReceptor(kind: String, method: String): String =
    "A $kind method cannot declare argument filters but `$method` does."
