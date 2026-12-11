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
import io.spine.server.command.model.AssigneeClass.asCommandAssigneeClass
import io.spine.server.command.model.CommanderClass.asCommanderClass
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.model.given.result.ArrayJustNothingReactor
import io.spine.server.model.given.result.ArrayNothingReactor
import io.spine.server.model.given.result.DoNothingCommander
import io.spine.server.model.given.result.EitherNothingReactor
import io.spine.server.model.given.result.IterableNothingReactor
import io.spine.server.model.given.result.JavaNothingReactor
import io.spine.server.model.given.result.JustNothingReactor
import io.spine.server.model.given.result.LegacyCommandsCommander
import io.spine.server.model.given.result.NestedCommandsCommander
import io.spine.server.model.given.result.NothingAssignee
import io.spine.server.model.given.result.NothingReactor
import io.spine.server.model.given.result.OptionalNothingReactor
import io.spine.server.model.given.result.OptionalTypeVariableNothingReactor
import io.spine.server.model.given.result.TypeVariableNothingReactor
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The check of receptors returning deprecated signal types should")
internal class DeprecatedResultSpec {

    @Test
    fun `describe a receptor returning the deprecated 'Nothing'`() {
        deprecatedResult(
            method = "`com.acme.TaskProcess.on(TaskDone)`",
            type = NOTHING
        ) shouldBe "The method `com.acme.TaskProcess.on(TaskDone)` returns the deprecated" +
                " `io.spine.server.model.Nothing`." +
                " Please use `io.spine.server.event.NoReaction` instead."
    }

    @Test
    fun `describe a function returning the deprecated 'DoNothing' by qualified names`() {
        deprecatedResult(
            method = "`com.acme.TaskCommander.on(TaskDone)`",
            type = DO_NOTHING,
            noun = MethodNoun.KOTLIN
        ) shouldBe "The function `com.acme.TaskCommander.on(TaskDone)` returns the deprecated" +
                " `io.spine.server.model.DoNothing`." +
                " Please use `io.spine.server.command.DoNothing` instead."
    }

    @Test
    fun `refuse to describe a type which is not deprecated`() {
        shouldThrow<IllegalArgumentException> {
            deprecatedResult(
                method = "`com.acme.TaskProcess.on(TaskDone)`",
                type = io.spine.server.event.NoReaction::class.java.name
            )
        }
    }

    @Test
    fun `map each deprecated type to its replacement`() {
        DeprecatedResultError.replacements shouldBe mapOf(
            NOTHING to io.spine.server.event.NoReaction::class.java.name,
            DO_NOTHING to io.spine.server.command.DoNothing::class.java.name
        )
    }

    @Test
    fun `reject a reactor returning 'Nothing'`() {
        assertRejected(NothingReactor::class.java, NOTHING) {
            asReactorClass(NothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning 'Just' of 'Nothing'`() {
        assertRejected(JustNothingReactor::class.java, NOTHING) {
            asReactorClass(JustNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning 'Optional' of 'Nothing'`() {
        assertRejected(OptionalNothingReactor::class.java, NOTHING) {
            asReactorClass(OptionalNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning 'Iterable' of 'Nothing'`() {
        assertRejected(IterableNothingReactor::class.java, NOTHING) {
            asReactorClass(IterableNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning a tuple with 'Nothing'`() {
        assertRejected(EitherNothingReactor::class.java, NOTHING) {
            asReactorClass(EitherNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a commander reacting to an event with the deprecated 'DoNothing'`() {
        assertRejected(DoNothingCommander::class.java, DO_NOTHING) {
            asCommanderClass(DoNothingCommander::class.java)
        }
    }

    @Test
    fun `reject a reactor returning an array of 'Nothing'`() {
        assertRejected(ArrayNothingReactor::class.java, NOTHING) {
            asReactorClass(ArrayNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning an array of 'Just' of 'Nothing'`() {
        assertRejected(ArrayJustNothingReactor::class.java, NOTHING) {
            asReactorClass(ArrayJustNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a commander returning a list class of the deprecated 'DoNothing'`() {
        assertRejected(LegacyCommandsCommander::class.java, DO_NOTHING) {
            asCommanderClass(LegacyCommandsCommander::class.java)
        }
    }

    @Test
    fun `reject a commander returning a nested list class of the deprecated 'DoNothing'`() {
        assertRejected(NestedCommandsCommander::class.java, DO_NOTHING) {
            asCommanderClass(NestedCommandsCommander::class.java)
        }
    }

    @Test
    fun `reject a reactor returning a type variable bounded by 'Nothing'`() {
        assertRejected(TypeVariableNothingReactor::class.java, NOTHING) {
            asReactorClass(TypeVariableNothingReactor::class.java)
        }
    }

    @Test
    fun `reject a reactor returning 'Optional' of a type variable bounded by 'Nothing'`() {
        assertRejected(OptionalTypeVariableNothingReactor::class.java, NOTHING) {
            asReactorClass(OptionalTypeVariableNothingReactor::class.java)
        }
    }

    @Test
    @Suppress("DEPRECATION") // The deprecated types are what the test checks.
    fun `reject the deprecated types returned through a broader return type`() {
        val nothing = shouldThrow<IllegalOutcomeException> {
            MethodResult.from(Nothing.getDefaultInstance())
        }
        nothing.message shouldBe "A receptor returned the deprecated `$NOTHING`." +
                " Please use `io.spine.server.event.NoReaction` instead."
        val doNothing = shouldThrow<IllegalOutcomeException> {
            MethodResult.from(listOf(DoNothing.getDefaultInstance()))
        }
        doNothing.message shouldBe "A receptor returned the deprecated `$DO_NOTHING`." +
                " Please use `io.spine.server.command.DoNothing` instead."
    }

    @Test
    fun `reject an assignee returning 'Nothing'`() {
        val assignee = NothingAssignee::class.java
        val error = shouldThrow<DeprecatedResultError> {
            asCommandAssigneeClass(assignee)
        }
        error.message shouldBe "The function `${assignee.name}.handle(PmCreateProject)`" +
                " returns the deprecated `$NOTHING`." +
                " Please use `io.spine.server.event.NoReaction` instead."
    }

    @Test
    fun `call a receptor declared in Java a method`() {
        val reactor = JavaNothingReactor::class.java
        val error = shouldThrow<DeprecatedResultError> {
            asReactorClass(reactor)
        }
        error.message shouldBe "The method `${reactor.name}.on(PmProjectCreated)`" +
                " returns the deprecated `$NOTHING`." +
                " Please use `io.spine.server.event.NoReaction` instead."
    }

    @Test
    fun `provide the ID of the compile-time suppression`() {
        DeprecatedResultError.SUPPRESSION_ID shouldBe "DeprecatedReceptorResult"
    }

    private fun assertRejected(handler: Class<*>, type: String, build: () -> Any) {
        val error = shouldThrow<DeprecatedResultError> {
            build()
        }
        error.message shouldBe deprecatedResult(
            method = "`${handler.name}.on(PmProjectCreated)`",
            type = type,
            noun = MethodNoun.KOTLIN
        )
    }

    private companion object {
        const val NOTHING = "io.spine.server.model.Nothing"
        const val DO_NOTHING = "io.spine.server.model.DoNothing"
    }
}
