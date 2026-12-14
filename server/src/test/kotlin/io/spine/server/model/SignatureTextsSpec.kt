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
import io.spine.server.model.UnfilteredReceptorKind.COMMAND_ACCEPTING
import io.spine.server.model.UnfilteredReceptorKind.STATE_SUBSCRIBER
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
    fun `tell that two receptors receive the same messages`() {
        duplicateReceptors(
            cls = "com.acme.Task",
            first = "com.acme.Task.on(TaskDone)",
            second = "com.acme.Task.handle(TaskDone)",
            annotation = "React"
        ) shouldBe
                "The class `com.acme.Task` declares the methods `com.acme.Task.on(TaskDone)`" +
                " and `com.acme.Task.handle(TaskDone)`, which are annotated with `@React`" +
                " and receive the same messages." +
                " A class can have only one `@React` method for a message."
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
    fun `tell that a receptor cannot be filtered`() {
        filteredReceptor(COMMAND_ACCEPTING, "com.acme.Task.handle(StartTask)") shouldBe
                "A command accepting method cannot declare argument filters" +
                " but `com.acme.Task.handle(StartTask)` does."
        filteredReceptor(STATE_SUBSCRIBER, "com.acme.Tasks.on(TaskList)") shouldBe
                "A state subscriber method cannot declare argument filters" +
                " but `com.acme.Tasks.on(TaskList)` does."
    }
}
