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

package io.spine.server.event

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.server.tuple.EitherOf2
import io.spine.test.shared.event.SomethingHappened
import io.spine.testing.logging.mute.MuteLogging
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("`Reaction` should")
internal class ReactionSpec {

    @Test
    fun `do not allow adding more react methods`() {
        assertThrows<IllegalStateException> {
            GreedyReaction()
        }
    }

    @Test
    fun `name a local class which declares more react methods`() {
        class LocalGreedyReaction : Reaction<NoReaction>() {

            @React
            override fun whenever(event: NoReaction): Just<NoReaction> =
                Just.noReaction

            @React
            fun on(@Suppress("UNUSED_PARAMETER") e: SomethingHappened): Just<NoReaction> =
                Just.noReaction
        }

        val error = assertThrows<IllegalStateException> {
            LocalGreedyReaction()
        }

        error.message shouldContain "`${LocalGreedyReaction::class.java.name}`"
        error.message shouldContain "it accepts 2: ["
    }

    @Test
    fun `tell that a reaction without a react method accepts no events`() {
        class ForgetfulReaction : Reaction<NoReaction>() {

            override fun whenever(event: NoReaction): Just<NoReaction> =
                Just.noReaction
        }

        val error = assertThrows<IllegalStateException> {
            ForgetfulReaction()
        }

        error.message shouldContain "it accepts none."
    }

    @Test
    @MuteLogging(WHY_MUTE)
    fun `allow using 'Just' in return value`() {
        val reaction = object : Reaction<SomethingHappened>() {
            @React
            public override fun whenever(event: SomethingHappened): Just<NoReaction> {
                return Just.noReaction
            }
        }
        reaction.whenever(somethingHappened) shouldBe Just.noReaction
    }

    @Test
    @MuteLogging(WHY_MUTE)
    fun `allow using 'Either' in return value`() {
        object : Reaction<SomethingHappened>() {
            @React
            public override fun whenever(
                event: SomethingHappened
            ): EitherOf2<NoReaction, NoReaction> = noReaction().asA()
        }.let {
            it.whenever(somethingHappened) shouldBe EitherOf2.withA(noReaction)
        }
    }

    companion object {
        const val WHY_MUTE = """
            We make the method `whenever()` `public` to be able to call it from outside.
            A `public` reacting method causes a warning because of unnecessary exposure.
        """
        val somethingHappened: SomethingHappened = SomethingHappened.getDefaultInstance()
        val noReaction: NoReaction = NoReaction.getDefaultInstance()
    }
}

/**
 * The policy that attempts to define a `@React` receptor to handle more than one
 * event type, as required by the `Policy` contract.
 */
private class GreedyReaction : Reaction<NoReaction>() {

    @React
    override fun whenever(event: NoReaction): Just<NoReaction> =
        Just.noReaction

    @React
    fun on(@Suppress("UNUSED_PARAMETER") e: SomethingHappened): Just<NoReaction> =
        Just.noReaction
}
