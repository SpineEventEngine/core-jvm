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

/*
 * The texts of the errors in the signatures of receptors.
 *
 * The functions take plain strings, so that the runtime and the checks at compile time
 * report the same problems with the same texts. They only compose the text and do not
 * format their arguments.
 */
@file:JvmName("SignatureTexts")
@file:Suppress("TooManyFunctions") // One function per text, which the compile-time check shares.

package io.spine.server.model

/**
 * Tells that a receptor declares type parameters, which receptors cannot have.
 *
 * @param names The names of the type parameters, in the order of declaration.
 * @throws IllegalArgumentException If the list is empty.
 */
public fun typeParameters(names: List<String>): String {
    require(names.isNotEmpty()) { "There must be at least one type parameter." }
    val declared = if (names.size == 1) "the type parameter" else "type parameters"
    return "The method declares $declared ${names.joinToString { "`$it`" }}." +
            " Receptors cannot have type parameters."
}

/**
 * Tells that the Kotlin function of a receptor declares parameters with default values,
 * which receptors cannot have.
 *
 * @param names The names of the parameters with default values, in the order of declaration.
 * @throws IllegalArgumentException If the list is empty.
 */
public fun defaultValues(names: List<String>): String {
    require(names.isNotEmpty()) { "There must be at least one parameter." }
    val declared = if (names.size == 1) "the parameter" else "the parameters"
    val values = if (names.size == 1) "a default value" else "default values"
    return "The function declares $declared ${names.joinToString { "`$it`" }} with $values." +
            " Receptors cannot have parameters with default values."
}

/**
 * Tells that a receptor overrides a method of a superclass which is not marked
 * with [ContractFor][io.spine.core.ContractFor].
 *
 * The compile-time check can be suppressed with [ReceptorRules.SUPPRESSION_ID].
 *
 * @param method The reference to the receptor, such as `com.acme.Task.on(TaskDone)`.
 * @param contract The reference to the overridden method, such as `com.acme.Base.on(TaskDone)`.
 */
public fun contractNotMarked(method: String, contract: String): String =
    "The method `$method` overrides `$contract`, which is not marked with `@ContractFor`."

/**
 * Tells that a receptor overrides a contract method, but is not marked with the annotation
 * which the contract requires.
 *
 * The compile-time check can be suppressed with [ReceptorRules.SUPPRESSION_ID].
 *
 * @param method The reference to the receptor, such as `com.acme.Task.on(TaskDone)`.
 * @param contract The reference to the contract method, such as `com.acme.Base.on(TaskDone)`.
 * @param annotation The simple name of the annotation the contract requires, such as `React`.
 */
public fun contractHandlerMismatch(method: String, contract: String, annotation: String): String =
    "The method `$method` overrides the contract `$contract`," +
            " but is not marked with `@$annotation`."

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
 * @param modifier The access modifier of the receptor as it is printed,
 *   such as `public` or `` `protected` ``.
 * @param recommended The recommended access modifiers as they are printed.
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
 * Tells that a receptor declares exceptions, though the receptors of its kind must not throw.
 *
 * @param thrown The qualified names of the declared exception classes.
 */
public fun prohibitedException(thrown: List<String>): String =
    "${methodThrows(thrown)} Throwing is not allowed for this kind of methods."

/**
 * Tells that a receptor declares exceptions other than the one which
 * the receptors of its kind may throw.
 *
 * @param thrown The qualified names of the declared exception classes.
 * @param allowed The qualified name of the allowed exception class.
 */
public fun prohibitedException(thrown: List<String>, allowed: String): String =
    "${methodThrows(thrown)} Only `$allowed` is allowed for this kind of methods."

private fun methodThrows(thrown: List<String>): String =
    "The method throws ${thrown.joinToString { "`$it`" }}."

/**
 * Lists the issues of a receptor signature.
 *
 * For example:
 * ```
 * The method `com.acme.TaskProcess.on(TaskDone)` is declared with an issue:
 *  - Error: Invalid parameter types. Please refer to the documentation of `@React` ...
 * ```
 *
 * The errors go first, followed by the warnings.
 *
 * @param method The reference to the method, such as `com.acme.TaskProcess.on(TaskDone)`.
 * @param errors The texts of the errors.
 * @param warnings The texts of the warnings.
 * @throws IllegalArgumentException If there are neither errors nor warnings.
 */
public fun signatureMismatch(
    method: String,
    errors: List<String>,
    warnings: List<String> = emptyList()
): String {
    val count = errors.size + warnings.size
    require(count > 0) { "There must be at least one issue with the method `$method`." }
    val issues = if (count > 1) "issues" else "an issue"
    val lines = errors.map { " - Error: $it" } + warnings.map { " - Warning: $it" }
    return "The method `$method` is declared with $issues:" + System.lineSeparator() +
            lines.joinToString(System.lineSeparator())
}

/**
 * Tells that a class declares two receptors with the same annotation, which receive
 * the same messages.
 *
 * Such receptors take the same message type. If they receive rejections and take
 * the command that caused the rejection, they take the same type of the command.
 * If they filter the messages, they filter them by the same value of the same field.
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param first The reference to the first receptor, such as `com.acme.Task.on(TaskDone)`.
 * @param second The reference to the second receptor.
 * @param annotation The simple name of the receptor annotation, such as `React`.
 */
public fun duplicateReceptors(
    cls: String,
    first: String,
    second: String,
    annotation: String
): String =
    "The class `$cls` declares the methods `$first` and `$second`," +
            " which are annotated with `@$annotation` and receive the same messages." +
            " A class can have only one `@$annotation` method for a message."

/**
 * Tells that two receptors of a class filter the same message type by different fields.
 *
 * The compile-time check can be suppressed with [HandlerFieldFilterClashError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param first The reference to the first receptor, such as `com.acme.Task.on(TaskDone)`.
 * @param second The reference to the second receptor.
 */
public fun filterClash(cls: String, first: String, second: String): String =
    "The class `$cls` declares the methods `$first` and `$second`," +
            " which filter the same message type by different fields." +
            " A class can filter a message type by one field only."

/**
 * Tells that a receptor of the given kind declares an argument filter, which
 * the receptors of this kind cannot have.
 *
 * The compile-time check can be suppressed with [ReceptorRules.SUPPRESSION_ID].
 *
 * @param kind The kind of the receptor.
 * @param method The reference to the receptor, such as `com.acme.Task.handle(StartTask)`.
 */
public fun filteredReceptor(kind: UnfilteredReceptorKind, method: String): String =
    "A $kind method cannot declare argument filters but `$method` does."
