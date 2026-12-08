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
import io.spine.server.command.Command
import io.spine.server.command.DoNothing
import io.spine.server.tuple.EitherOf2
import io.spine.test.shared.event.SomethingHappened
import io.spine.testing.logging.mute.MuteLogging
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("`Policy` should")
internal class PolicySpec {

    @Test
    fun `do not allow adding more command methods`() {
        assertThrows<IllegalStateException> {
            GreedyPolicy()
        }
    }

    @Test
    @MuteLogging(WHY_MUTE)
    fun `allow returning a single command as Iterable`() {
        val policy = object : Policy<SomethingHappened>() {
            @Command
            public override fun whenever(event: SomethingHappened): List<DoNothing> =
                listOf(doNothing())
        }
        policy.whenever(somethingHappened) shouldBe listOf(DoNothing.getDefaultInstance())
    }

    @Test
    @MuteLogging(WHY_MUTE)
    fun `allow using 'Either' in return value`() {
        object : Policy<SomethingHappened>() {
            @Command
            public override fun whenever(
                event: SomethingHappened
            ): EitherOf2<DoNothing, DoNothing> =
                EitherOf2.withA(doNothing())
        }.let {
            it.whenever(somethingHappened) shouldBe EitherOf2.withA(DoNothing.getDefaultInstance())
        }
    }

    companion object {
        const val WHY_MUTE = """
            We make the method `whenever()` `public` to be able to call it from outside.
            A `public` reacting method causes a warning because of unnecessary exposure.
        """
        val somethingHappened: SomethingHappened = SomethingHappened.getDefaultInstance()
    }
}

/**
 * A policy that attempts to define two `@Command` receptors to handle more than one
 * event type, which is not allowed by the `Policy` contract.
 */
private class GreedyPolicy : Policy<SomethingHappened>() {

    @Command
    override fun whenever(event: SomethingHappened): List<DoNothing> =
        listOf(doNothing())

    /**
     * In reality `NoReaction` is never dispatched, but that's OK for this stub receptor.
     */
    @Command
    fun on(@Suppress("UNUSED_PARAMETER") e: NoReaction): List<DoNothing> =
        listOf(doNothing())
}
