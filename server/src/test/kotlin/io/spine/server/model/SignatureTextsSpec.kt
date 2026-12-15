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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The texts of receptor signature errors should")
internal class SignatureTextsSpec {

    private val nl = System.lineSeparator()

    @Test
    fun `tell that the method declares a type parameter`() {
        typeParameters(listOf("E")) shouldBe
                "The method declares the type parameter `E`." +
                " Receptors cannot have type parameters."
    }

    @Test
    fun `tell that the method declares type parameters`() {
        typeParameters(listOf("E", "F")) shouldBe
                "The method declares type parameters `E`, `F`." +
                " Receptors cannot have type parameters."
    }

    @Test
    fun `require at least one type parameter`() {
        shouldThrow<IllegalArgumentException> { typeParameters(emptyList()) }
    }

    @Test
    fun `tell that the function declares a parameter with a default value`() {
        defaultValues(listOf("context")) shouldBe
                "The function declares the parameter `context` with a default value." +
                " Receptors cannot have parameters with default values."
    }

    @Test
    fun `tell that the function declares parameters with default values`() {
        defaultValues(listOf("event", "context")) shouldBe
                "The function declares the parameters `event`, `context` with default values." +
                " Receptors cannot have parameters with default values."
    }

    @Test
    fun `require at least one parameter with a default value`() {
        shouldThrow<IllegalArgumentException> {
            defaultValues(emptyList())
        }
    }

    @Test
    fun `tell that an overridden method is not a contract`() {
        contractNotMarked(
            method = "com.acme.Task.on(TaskDone)",
            contract = "com.acme.Base.on(TaskDone)"
        ) shouldBe
                "The method `com.acme.Task.on(TaskDone)` overrides" +
                " `com.acme.Base.on(TaskDone)`, which is not marked with `@ContractFor`."
    }

    @Test
    fun `tell which annotation a contract requires`() {
        contractHandlerMismatch(
            method = "com.acme.Task.on(TaskDone)",
            contract = "com.acme.Base.on(TaskDone)",
            annotation = "React"
        ) shouldBe
                "The method `com.acme.Task.on(TaskDone)` overrides the contract" +
                " `com.acme.Base.on(TaskDone)`, but is not marked with `@React`."
    }

    @Test
    fun `tell that the return type does not match`() {
        returnTypeMismatch("React") shouldBe
                "The return type does not match the constraints set for `@React`-annotated method."
    }

    @Test
    fun `tell that the parameters do not match`() {
        parametersMismatch("Assign") shouldBe "Invalid parameter types." +
                " Please refer to the documentation of `@Assign` for allowed types of parameters."
    }

    @Test
    fun `tell that the access modifier is not recommended`() {
        accessModifierMismatch(
            modifier = "public",
            recommended = listOf("`private`", "package-private"),
            annotation = "React"
        ) shouldBe
                "The access modifier is public." +
                " We recommend it to be one of: `private`, package-private." +
                " Please refer to the documentation of `@React` for details."
    }

    @Test
    fun `tell that throwing is not allowed`() {
        prohibitedException(listOf("java.io.IOException", "java.lang.Exception")) shouldBe
                "The method throws `java.io.IOException`, `java.lang.Exception`." +
                " Throwing is not allowed for this kind of methods."
    }

    @Test
    fun `tell which exception is allowed`() {
        val allowed = "io.spine.base.RejectionThrowable"
        prohibitedException(listOf("java.io.IOException"), allowed) shouldBe
                "The method throws `java.io.IOException`." +
                " Only `io.spine.base.RejectionThrowable` is allowed for this kind of methods."
    }

    @Test
    fun `list a single issue of a signature`() {
        signatureMismatch("com.acme.Task.on(TaskDone)", listOf("Wrong.")) shouldBe
                "The method `com.acme.Task.on(TaskDone)` is declared with an issue:$nl" +
                " - Error: Wrong."
    }

    @Test
    fun `list errors before warnings`() {
        signatureMismatch("com.acme.Task.on(TaskDone)", listOf("Wrong."), listOf("Odd.")) shouldBe
                "The method `com.acme.Task.on(TaskDone)` is declared with issues:$nl" +
                " - Error: Wrong.$nl" +
                " - Warning: Odd."
    }

    @Test
    fun `require at least one issue`() {
        shouldThrow<IllegalArgumentException> {
            signatureMismatch("com.acme.Task.on(TaskDone)", emptyList())
        }
    }

    @Test
    fun `tell that a class has more than one receptor of a command`() {
        duplicateCommandReceptors(
            cls = "com.acme.TaskAggregate",
            annotation = "Assign",
            command = "StartTask",
            methods = listOf("handle(StartTask)", "start(StartTask, CommandContext)")
        ) shouldBe
                "The class `com.acme.TaskAggregate` has more than one `@Assign` method" +
                " for the command `StartTask`:$nl" +
                " - `handle(StartTask)`$nl" +
                " - `start(StartTask, CommandContext)`$nl" +
                "A class can have only one `@Assign` method for a command." +
                " Keep one of these methods."
    }

    @Test
    fun `tell that a class has more than one unfiltered receptor of an event`() {
        duplicateEventReceptors(
            cls = "com.acme.TaskView",
            annotation = "Subscribe",
            event = "TaskDone",
            methods = listOf("on(TaskDone)", "update(TaskDone, EventContext)")
        ) shouldBe
                "The class `com.acme.TaskView` has more than one `@Subscribe` method" +
                " for the event `TaskDone`:$nl" +
                " - `on(TaskDone)`$nl" +
                " - `update(TaskDone, EventContext)`$nl" +
                "An event can reach only one `@Subscribe` method of a class." +
                " Keep one of these methods, or filter the event in each of them" +
                " by the same field and a different value:" +
                " `@Where(field = \"...\", equals = \"...\")`."
    }

    @Test
    fun `tell that receptors of an event filter it by the same value`() {
        duplicateFilterValues(
            cls = "com.acme.Counter",
            annotation = "React",
            event = "Int32Imported",
            field = "value",
            methods = mapOf("on1(Int32Imported)" to "1", "onOne(Int32Imported)" to "+1")
        ) shouldBe
                "The class `com.acme.Counter` has more than one `@React` method" +
                " for the event `Int32Imported` filtered by the same value of `value`:$nl" +
                " - `on1(Int32Imported)` with `@Where(field = \"value\", equals = \"1\")`$nl" +
                " - `onOne(Int32Imported)` with `@Where(field = \"value\", equals = \"+1\")`$nl" +
                "These filters accept the same events, and an event can reach only one" +
                " `@React` method of a class." +
                " Keep one of these methods, or give each of them a different value."
    }

    @Test
    fun `tell that a class has more than one subscriber to an entity state`() {
        duplicateStateSubscribers(
            cls = "com.acme.Dashboard",
            state = "Task",
            methods = listOf("on(Task)", "refresh(Task, EventContext)")
        ) shouldBe
                "The class `com.acme.Dashboard` has more than one `@Subscribe` method" +
                " for the state `Task`:$nl" +
                " - `on(Task)`$nl" +
                " - `refresh(Task, EventContext)`$nl" +
                "A class can have only one subscriber to an entity state." +
                " Keep one of these methods."
    }

    @Test
    fun `tell that receptors of a rejection do not take the rejected command`() {
        duplicateRejectionReceptors(
            cls = "com.acme.TaskWatch",
            annotation = "React",
            rejection = "TaskNotFound",
            methods = listOf("log(TaskNotFound, CommandContext)", "on(TaskNotFound)")
        ) shouldBe
                "The class `com.acme.TaskWatch` has more than one `@React` method" +
                " for the rejection `TaskNotFound`:$nl" +
                " - `log(TaskNotFound, CommandContext)`$nl" +
                " - `on(TaskNotFound)`$nl" +
                "A rejection can reach only one `@React` method of a class," +
                " and a `CommandContext` parameter does not make methods different." +
                " Keep one of these methods, or add the rejected command as the second" +
                " parameter so that each method takes the rejections of a different command:" +
                " `log(TaskNotFound, <command>)` or `log(TaskNotFound, <command>, CommandContext)`."
    }

    @Test
    fun `tell that receptors of a rejection take the same rejected command`() {
        duplicateRejectionCommandReceptors(
            cls = "com.acme.TaskWatch",
            annotation = "React",
            rejection = "TaskNotFound",
            command = "StartTask",
            methods = listOf(
                "log(TaskNotFound, StartTask, CommandContext)",
                "on(TaskNotFound, StartTask)"
            )
        ) shouldBe
                "The class `com.acme.TaskWatch` has more than one `@React` method" +
                " for the rejection `TaskNotFound` of the command `StartTask`:$nl" +
                " - `log(TaskNotFound, StartTask, CommandContext)`$nl" +
                " - `on(TaskNotFound, StartTask)`$nl" +
                "A class can have only one `@React` method for the rejections of a command." +
                " Keep one of these methods."
    }

    @Test
    fun `list all the duplicate receptors`() {
        duplicateStateSubscribers(
            cls = "com.acme.Dashboard",
            state = "Task",
            methods = listOf("a(Task)", "b(Task)", "c(Task)")
        ) shouldBe
                "The class `com.acme.Dashboard` has more than one `@Subscribe` method" +
                " for the state `Task`:$nl" +
                " - `a(Task)`$nl" +
                " - `b(Task)`$nl" +
                " - `c(Task)`$nl" +
                "A class can have only one subscriber to an entity state." +
                " Keep one of these methods."
    }

    @Test
    fun `require at least two duplicate receptors`() {
        shouldThrow<IllegalArgumentException> {
            duplicateCommandReceptors(
                "com.acme.Task", "Assign", "StartTask", listOf("on(StartTask)")
            )
        }
    }

    @Test
    fun `tell that two receptors filter by different fields`() {
        filterClash(
            cls = "com.acme.Task",
            first = "com.acme.Task.on(TaskDone)",
            second = "com.acme.Task.handle(TaskDone)"
        ) shouldBe
                "The class `com.acme.Task` declares the methods `com.acme.Task.on(TaskDone)`" +
                " and `com.acme.Task.handle(TaskDone)`, which filter the same message type" +
                " by different fields. A class can filter a message type by one field only."
    }

    @Test
    fun `tell that a command receptor cannot be filtered`() {
        filteredCommandReceptor(
            cls = "com.acme.TaskAggregate",
            annotation = "Assign",
            command = "StartTask",
            method = "handle(StartTask)",
            field = "priority",
            value = "HIGH"
        ) shouldBe
                "The class `com.acme.TaskAggregate` has an `@Assign` method" +
                " for the command `StartTask` filtered with `@Where`:$nl" +
                " - `handle(StartTask)` with `@Where(field = \"priority\", equals = \"HIGH\")`$nl" +
                "A command has only one receptor, so it cannot be filtered." +
                " Remove `@Where` from this method."
    }

    @Test
    fun `use the article which fits the annotation of a filtered command receptor`() {
        filteredCommandReceptor(
            cls = "com.acme.TaskCommander",
            annotation = "Command",
            command = "StartTask",
            method = "start(StartTask)",
            field = "priority",
            value = "HIGH"
        ).lines().first() shouldBe
                "The class `com.acme.TaskCommander` has a `@Command` method" +
                " for the command `StartTask` filtered with `@Where`:"
    }

    @Test
    fun `tell that a subscriber to an entity state cannot be filtered`() {
        filteredStateSubscriber(
            cls = "com.acme.Dashboard",
            state = "Task",
            method = "on(Task)",
            field = "status",
            value = "DONE"
        ) shouldBe
                "The class `com.acme.Dashboard` has a `@Subscribe` method" +
                " for the state `Task` filtered with `@Where`:$nl" +
                " - `on(Task)` with `@Where(field = \"status\", equals = \"DONE\")`$nl" +
                "A subscriber to an entity state receives every change of the state," +
                " so it cannot filter it. Remove `@Where` from this method."
    }

    @Test
    fun `escape the field and the value of the filter`() {
        filteredStateSubscriber(
            cls = "com.acme.Dashboard",
            state = "Task",
            method = "on(Task)",
            field = "ti\"t\\le",
            value = "a\"b\\c\nd\re\tf"
        ).lines()[1] shouldBe
                " - `on(Task)` with `@Where(field = \"ti\\\"t\\\\le\"," +
                " equals = \"a\\\"b\\\\c\\nd\\re\\tf\")`"
    }
}
