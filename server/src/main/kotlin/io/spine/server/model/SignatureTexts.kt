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
 * report the same problems with the same texts. They compose the text around their
 * arguments, which they do not format, except that they escape the field and the value
 * of a `@Where` filter as string literals.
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
 * Tells that a class has more than one receptor of the same command.
 *
 * For example:
 * ```
 * The class `com.acme.TaskAggregate` has more than one `@Assign` method for the command ...
 *  - `handle(StartTask)`
 *  - `start(StartTask, CommandContext)`
 * A class can have only one `@Assign` method for a command. Keep one of these methods.
 * ```
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `Assign`.
 * @param command The simple name of the command type.
 * @param methods The short references to the receptors, such as `handle(StartTask)`.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateCommandReceptors(
    cls: String,
    annotation: String,
    command: String,
    methods: List<String>
): String = duplicates(
    "The class `$cls` has more than one `@$annotation` method for the command `$command`:",
    methods.map { "`$it`" },
    "A class can have only one `@$annotation` method for a command. Keep one of these methods."
)

/**
 * Tells that a class has more than one receptor of the same event, and none of them
 * filters the event.
 *
 * For example:
 * ```
 * The class `com.acme.TaskView` has more than one `@Subscribe` method for the event `TaskDone`:
 *  - `on(TaskDone)`
 *  - `update(TaskDone, EventContext)`
 * An event can reach only one `@Subscribe` method of a class. Keep one of these methods, ...
 * ```
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `Subscribe`.
 * @param event The simple name of the event type.
 * @param methods The short references to the receptors, such as `on(TaskDone)`.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateEventReceptors(
    cls: String,
    annotation: String,
    event: String,
    methods: List<String>
): String = duplicates(
    "The class `$cls` has more than one `@$annotation` method for the event `$event`:",
    methods.map { "`$it`" },
    "An event can reach only one `@$annotation` method of a class." +
            " Keep one of these methods, or filter the event in each of them" +
            " by the same field and a different value: `@Where(field = \"...\", equals = \"...\")`."
)

/**
 * Tells that a class has more than one receptor of the same event, which filter
 * the event by the same value of the same field.
 *
 * The values may be written differently but still be equal, such as `"1"` and `"+1"`
 * for a number, which is why the text shows the value of each receptor as it is written.
 *
 * For example:
 * ```
 * The class `com.acme.Counter` has more than one `@React` method for the event `Int32Imported` ...
 *  - `on1(Int32Imported)` with `@Where(field = "value", equals = "1")`
 *  - `onOne(Int32Imported)` with `@Where(field = "value", equals = "+1")`
 * These filters accept the same events, and an event can reach only one `@React` method ...
 * ```
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `React`.
 * @param event The simple name of the event type.
 * @param field The path of the filtered field, as `@Where` holds it.
 * @param methods The short references to the receptors, such as `on1(Int32Imported)`,
 *   each mapped to the value of its filter, as `@Where` holds it.
 *   The text lists them in the iteration order of the map.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateFilterValues(
    cls: String,
    annotation: String,
    event: String,
    field: String,
    methods: Map<String, String>
): String = duplicates(
    "The class `$cls` has more than one `@$annotation` method for the event `$event`" +
            " filtered by the same value of `$field`:",
    methods.map { (method, value) -> "`$method` with ${where(field, value)}" },
    "These filters accept the same events, and an event can reach only one" +
            " `@$annotation` method of a class." +
            " Keep one of these methods, or give each of them a different value."
)

/**
 * Tells that a class has more than one subscriber to the same entity state.
 *
 * For example:
 * ```
 * The class `com.acme.Dashboard` has more than one `@Subscribe` method for the state `Task`:
 *  - `on(Task)`
 *  - `refresh(Task, EventContext)`
 * A class can have only one subscriber to an entity state. Keep one of these methods.
 * ```
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param state The simple name of the entity state type.
 * @param methods The short references to the subscribers, such as `on(Task)`.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateStateSubscribers(cls: String, state: String, methods: List<String>): String =
    duplicates(
        "The class `$cls` has more than one `@Subscribe` method for the state `$state`:",
        methods.map { "`$it`" },
        "A class can have only one subscriber to an entity state. Keep one of these methods."
    )

/**
 * Tells that a class has more than one receptor of the same rejection, and none of them
 * takes the rejected command.
 *
 * For example:
 * ```
 * The class `com.acme.TaskWatch` has more than one `@React` method for the rejection ...
 *  - `on(TaskNotFound)`
 *  - `log(TaskNotFound, CommandContext)`
 * A rejection can reach only one `@React` method of a class, and a `CommandContext` parameter ...
 * ```
 *
 * The text suggests the name of the first method for a receptor that takes the command.
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `React`.
 * @param rejection The simple name of the rejection type.
 * @param methods The short references to the receptors, such as `on(TaskNotFound)`.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateRejectionReceptors(
    cls: String,
    annotation: String,
    rejection: String,
    methods: List<String>
): String {
    requireDuplicates(methods)
    val name = methods.first().substringBefore('(')
    return duplicates(
        "The class `$cls` has more than one `@$annotation` method for the rejection `$rejection`:",
        methods.map { "`$it`" },
        "A rejection can reach only one `@$annotation` method of a class," +
                " and a `CommandContext` parameter does not make methods different." +
                " Keep one of these methods, or add the rejected command as the second parameter" +
                " so that each method takes the rejections of a different command:" +
                " `$name($rejection, <command>)` or `$name($rejection, <command>, CommandContext)`."
    )
}

/**
 * Tells that a class has more than one receptor of the same rejection, which take
 * the same rejected command.
 *
 * For example:
 * ```
 * The class `com.acme.TaskWatch` has more than one `@React` method for the rejection ...
 *  - `on(TaskNotFound, StartTask)`
 *  - `log(TaskNotFound, StartTask, CommandContext)`
 * A class can have only one `@React` method for the rejections of a command. ...
 * ```
 *
 * The compile-time check can be suppressed with [DuplicateReceptorError.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `React`.
 * @param rejection The simple name of the rejection type.
 * @param command The simple name of the rejected command type.
 * @param methods The short references to the receptors, such as `on(TaskNotFound, StartTask)`.
 * @throws IllegalArgumentException If there are fewer than two methods.
 */
public fun duplicateRejectionCommandReceptors(
    cls: String,
    annotation: String,
    rejection: String,
    command: String,
    methods: List<String>
): String = duplicates(
    "The class `$cls` has more than one `@$annotation` method for the rejection `$rejection`" +
            " of the command `$command`:",
    methods.map { "`$it`" },
    "A class can have only one `@$annotation` method for the rejections of a command." +
            " Keep one of these methods."
)

/**
 * Composes the text of duplicate receptors from its opening, the lines which
 * describe the methods, and its closing.
 */
private fun duplicates(opening: String, lines: List<String>, closing: String): String {
    requireDuplicates(lines)
    return listing(opening, lines, closing)
}

private fun requireDuplicates(methods: List<String>) =
    require(methods.size > 1) { "There must be at least two duplicate receptors." }

private fun listing(opening: String, lines: List<String>, closing: String): String =
    (listOf(opening) + lines.map { " - $it" } + closing)
        .joinToString(System.lineSeparator())

/**
 * Renders the `@Where` annotation as it is written in the code.
 *
 * The field and the value are escaped as string literals, so that a quotation mark,
 * a backslash, or a line break in them neither ends the literal nor breaks the line.
 */
private fun where(field: String, value: String): String =
    "`@Where(field = ${field.quoted()}, equals = ${value.quoted()})`"

private fun String.quoted(): String =
    map { escapes[it] ?: it.toString() }
        .joinToString(separator = "", prefix = "\"", postfix = "\"")

private val escapes = mapOf(
    '\\' to "\\\\",
    '"' to "\\\"",
    '\n' to "\\n",
    '\r' to "\\r",
    '\t' to "\\t"
)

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
 * Tells that a command receptor filters its command with `@Where`.
 *
 * For example:
 * ```
 * The class `com.acme.TaskAggregate` has an `@Assign` method for the command `StartTask` ...
 *  - `handle(StartTask)` with `@Where(field = "priority", equals = "HIGH")`
 * A command has only one receptor, so it cannot be filtered. Remove `@Where` from this method.
 * ```
 *
 * The compile-time check can be suppressed with [ReceptorRules.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param annotation The simple name of the receptor annotation, such as `Assign`.
 * @param command The simple name of the command type.
 * @param method The short reference to the receptor, such as `handle(StartTask)`.
 * @param field The path of the filtered field, as `@Where` holds it.
 * @param value The value of the filter, as `@Where` holds it.
 */
@Suppress("LongParameterList") // Each argument is a part of the text.
public fun filteredCommandReceptor(
    cls: String,
    annotation: String,
    command: String,
    method: String,
    field: String,
    value: String
): String = listing(
    "The class `$cls` has ${article(annotation)} `@$annotation` method" +
            " for the command `$command` filtered with `@Where`:",
    listOf("`$method` with ${where(field, value)}"),
    "A command has only one receptor, so it cannot be filtered." +
            " Remove `@Where` from this method."
)

/**
 * Tells that a subscriber to an entity state filters the state with `@Where`.
 *
 * For example:
 * ```
 * The class `com.acme.Dashboard` has a `@Subscribe` method for the state `Task` ...
 *  - `on(Task)` with `@Where(field = "status", equals = "DONE")`
 * A subscriber to an entity state receives every change of the state, so it cannot ...
 * ```
 *
 * The compile-time check can be suppressed with [ReceptorRules.SUPPRESSION_ID].
 *
 * @param cls The qualified name of the class.
 * @param state The simple name of the entity state type.
 * @param method The short reference to the subscriber, such as `on(Task)`.
 * @param field The path of the filtered field, as `@Where` holds it.
 * @param value The value of the filter, as `@Where` holds it.
 */
public fun filteredStateSubscriber(
    cls: String,
    state: String,
    method: String,
    field: String,
    value: String
): String = listing(
    "The class `$cls` has a `@Subscribe` method for the state `$state` filtered with `@Where`:",
    listOf("`$method` with ${where(field, value)}"),
    "A subscriber to an entity state receives every change of the state," +
            " so it cannot filter it. Remove `@Where` from this method."
)

/**
 * Returns the indefinite article for the name of an annotation, chosen by how the name
 * is pronounced: "an `@Assign`", but "a `@Command`".
 */
private fun article(annotation: String): String =
    if (annotation.take(1).uppercase() in vowels) "an" else "a"

private val vowels = setOf("A", "E", "I", "O", "U")
