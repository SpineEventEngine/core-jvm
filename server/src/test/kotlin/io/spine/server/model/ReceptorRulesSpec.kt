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

import com.google.protobuf.Empty
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.base.CommandMessage
import io.spine.base.EventMessage
import io.spine.base.RejectionMessage
import io.spine.base.RejectionThrowable
import io.spine.core.CommandContext
import io.spine.core.Subscribe
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.DoNothing
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.ParamRule.Companion.exactly
import io.spine.server.model.ParamRule.Companion.implementing
import io.spine.server.model.ParamsRule.COMMAND
import io.spine.server.model.ParamsRule.COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.EVENT
import io.spine.server.model.ParamsRule.EVENT_AND_CONTEXT
import io.spine.server.model.ParamsRule.REJECTION_AND_COMMAND
import io.spine.server.model.ParamsRule.REJECTION_AND_COMMAND_CONTEXT
import io.spine.server.model.ParamsRule.REJECTION_COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.STATE
import io.spine.server.model.ParamsRule.STATE_AND_EVENT_CONTEXT
import io.spine.server.model.ResultRule.Companion.iterable
import io.spine.server.model.ResultRule.Companion.optional
import io.spine.server.model.ResultRule.Companion.single
import java.util.Optional
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ReceptorRules` should")
internal class ReceptorRulesSpec {

    @Test
    fun `allow '@Assign' to take a command, return events, and throw rejections`() {
        with(ReceptorRules.ASSIGN) {
            annotation shouldBe Assign::class
            params shouldContainExactly listOf(COMMAND, COMMAND_AND_CONTEXT)
            results shouldContainExactly listOf(
                single<EventMessage>(),
                iterable<EventMessage>()
            )
            prohibitedResults.shouldBeEmpty()
            mayReturnIgnored shouldBe false
            allowedThrowable shouldBe RejectionThrowable::class
        }
    }

    @Test
    fun `allow '@Command' substituting a command to return commands and throw rejections`() {
        with(ReceptorRules.COMMAND_SUBSTITUTE) {
            annotation shouldBe Command::class
            firstParamIsCommand shouldBe true
            params shouldContainExactly listOf(COMMAND, COMMAND_AND_CONTEXT)
            results shouldContainExactly listOf(
                single<CommandMessage>(),
                iterable<CommandMessage>()
            )
            mayReturnIgnored shouldBe false
            allowedThrowable shouldBe RejectionThrowable::class
        }
    }

    @Test
    fun `allow '@Command' reacting to an event to return optional commands, but not to throw`() {
        with(ReceptorRules.COMMAND_REACTION) {
            annotation shouldBe Command::class
            firstParamIsCommand shouldBe false
            params shouldContainExactly listOf(
                EVENT,
                EVENT_AND_CONTEXT,
                REJECTION_AND_COMMAND_CONTEXT
            )
            results shouldContainExactly listOf(
                single<CommandMessage>(),
                iterable<CommandMessage>(),
                optional<CommandMessage>()
            )
            mayReturnIgnored shouldBe true
            allowedThrowable.shouldBeNull()
        }
    }

    @Test
    fun `allow '@React' to return events, but not rejections`() {
        with(ReceptorRules.REACT) {
            annotation shouldBe React::class
            params shouldContainExactly listOf(
                EVENT,
                EVENT_AND_CONTEXT,
                REJECTION_AND_COMMAND_CONTEXT,
                REJECTION_AND_COMMAND,
                REJECTION_COMMAND_AND_CONTEXT
            )
            results shouldContainExactly listOf(
                single<EventMessage>(),
                iterable<EventMessage>(),
                optional<EventMessage>()
            )
            prohibitedResults shouldContainExactly listOf(
                single<RejectionMessage>(),
                iterable<RejectionMessage>(),
                optional<RejectionMessage>()
            )
            mayReturnIgnored shouldBe true
            allowedThrowable.shouldBeNull()
        }
    }

    @Test
    fun `allow '@Subscribe' to take the parameters of '@React' or an entity state`() {
        with(ReceptorRules.SUBSCRIBE) {
            annotation shouldBe Subscribe::class
            params shouldContainExactly ReceptorRules.REACT.params +
                    listOf(STATE, STATE_AND_EVENT_CONTEXT)
            results.shouldBeEmpty()
            allowedThrowable.shouldBeNull()
        }
    }

    @Test
    fun `require the entity option only for entity states`() {
        ParamsRule.entries.filter { it.requiresEntityOption } shouldBe
                listOf(STATE, STATE_AND_EVENT_CONTEXT)
    }

    @Test
    fun `match the context of a command exactly`() {
        COMMAND_AND_CONTEXT.params shouldContainExactly listOf(
            implementing<CommandMessage>(),
            exactly<CommandContext>()
        )
    }

    @Test
    fun `refuse to implement a class which is not an interface`() {
        shouldThrow<IllegalArgumentException> {
            implementing<CommandContext>()
        }
    }

    @Test
    fun `list the ignored results`() {
        ReceptorRules.ignoredResults shouldContainExactly listOf(
            NoReaction.getDefaultInstance(),
            DoNothing.getDefaultInstance(),
            Empty.getDefaultInstance()
        )
    }

    @Test
    fun `find the rules by the annotation and the first parameter`() {
        ReceptorRules.of(Assign::class, firstParamIsCommand = true) shouldBeSameInstanceAs
                ReceptorRules.ASSIGN
        ReceptorRules.of(Command::class, firstParamIsCommand = true) shouldBeSameInstanceAs
                ReceptorRules.COMMAND_SUBSTITUTE
        ReceptorRules.of(Command::class, firstParamIsCommand = false) shouldBeSameInstanceAs
                ReceptorRules.COMMAND_REACTION
        ReceptorRules.of(React::class, firstParamIsCommand = false) shouldBeSameInstanceAs
                ReceptorRules.REACT
        ReceptorRules.of(Subscribe::class, firstParamIsCommand = false) shouldBeSameInstanceAs
                ReceptorRules.SUBSCRIBE
    }

    @Test
    fun `tell the lists of parameters which start with a command`() {
        ParamsRule.entries.filter { it.firstIsCommand } shouldBe
                listOf(COMMAND, COMMAND_AND_CONTEXT)
    }

    @Test
    fun `tell the receptors whose first parameter is a command`() {
        ReceptorRules.entries.filter { it.firstParamIsCommand } shouldBe
                listOf(ReceptorRules.ASSIGN, ReceptorRules.COMMAND_SUBSTITUTE)
    }

    @Test
    fun `agree within each receptor on whether the first parameter is a command`() {
        ReceptorRules.entries.forEach { rules ->
            withClue(rules) {
                rules.params.map { it.firstIsCommand }.distinct() shouldHaveSize 1
            }
        }
    }

    @Test
    fun `name the annotation and the kind of the first parameter`() {
        ReceptorRules.ASSIGN.toString() shouldBe "ReceptorRules(@Assign)"
        ReceptorRules.REACT.toString() shouldBe "ReceptorRules(@React)"
        ReceptorRules.COMMAND_SUBSTITUTE.toString() shouldBe
                "ReceptorRules(@Command accepting a command)"
        ReceptorRules.COMMAND_REACTION.toString() shouldBe
                "ReceptorRules(@Command accepting an event)"
    }

    @Test
    fun `tell the allowed type of 'Throwable' as a Java class`() {
        ReceptorSignature.throwableAllowedBy(ReceptorRules.ASSIGN) shouldBe
                Optional.of(RejectionThrowable::class.java)
        ReceptorSignature.throwableAllowedBy(ReceptorRules.SUBSCRIBE) shouldBe Optional.empty()
    }

    @Test
    fun `cover each receptor annotation`() {
        ReceptorRules.entries.map { it.annotation.java }.toSet() shouldBe Receptors.all.toSet()
    }

    @Test
    fun `refuse to find the rules for an annotation other than of a receptor`() {
        shouldThrow<IllegalArgumentException> {
            ReceptorRules.of(Deprecated::class, firstParamIsCommand = false)
        }
    }

    @Test
    fun `provide the ID of the compile-time suppression`() {
        ReceptorRules.SUPPRESSION_ID shouldBe "ReceptorSignature"
    }
}
