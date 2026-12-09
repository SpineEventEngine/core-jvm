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

// The fixtures return the deprecated `Nothing` and `DoNothing` of `io.spine.server.model`
// to be rejected, as the tests show; the replacements are `io.spine.server.event.NoReaction`
// and `io.spine.server.command.DoNothing`. The receptors never read their parameters.
@file:Suppress("DEPRECATION", "UNUSED_PARAMETER")

package io.spine.server.model.given.result

import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.Just
import io.spine.server.event.React
import io.spine.server.model.DoNothing
import io.spine.server.model.Nothing
import io.spine.server.tuple.EitherOf2
import io.spine.test.procman.command.PmCreateProject
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import java.util.Optional

/**
 * An event reactor which returns the deprecated `Nothing`.
 */
internal class NothingReactor : AbstractEventReactor() {

    @React
    internal fun on(event: PmProjectCreated): Nothing = Nothing.getDefaultInstance()
}

/**
 * An event reactor which returns `Just<Nothing>`.
 */
internal class JustNothingReactor : AbstractEventReactor() {

    @React
    internal fun on(event: PmProjectCreated): Just<Nothing> =
        Just(Nothing.getDefaultInstance())
}

/**
 * An event reactor which returns `Optional<Nothing>`.
 */
internal class OptionalNothingReactor : AbstractEventReactor() {

    @React
    internal fun on(event: PmProjectCreated): Optional<Nothing> = Optional.empty()
}

/**
 * An event reactor which returns `Iterable<Nothing>`.
 */
internal class IterableNothingReactor : AbstractEventReactor() {

    @React
    internal fun on(event: PmProjectCreated): Iterable<Nothing> = listOf()
}

/**
 * An event reactor which returns a tuple with `Nothing`.
 */
internal class EitherNothingReactor : AbstractEventReactor() {

    @React
    internal fun on(event: PmProjectCreated): EitherOf2<PmProjectStarted, Nothing> =
        EitherOf2.withB(Nothing.getDefaultInstance())
}

/**
 * A command assignee which returns the deprecated `Nothing`.
 */
internal class NothingAssignee : AbstractAssignee() {

    @Assign
    internal fun handle(command: PmCreateProject): Nothing = Nothing.getDefaultInstance()
}

/**
 * A commander which reacts to an event with the deprecated `DoNothing`.
 */
internal class DoNothingCommander : AbstractCommander() {

    @Command
    internal fun on(event: PmProjectCreated): DoNothing = DoNothing.getDefaultInstance()
}
