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

@file:Suppress("UNUSED_PARAMETER") // The methods are only inspected, never called.

package io.spine.server.model.given.map

import io.spine.core.CommandContext
import io.spine.core.EventContext
import io.spine.core.Subscribe
import io.spine.core.Where
import io.spine.model.contexts.projects.command.SigCreateProject
import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject
import io.spine.server.model.DuplicateReceptorError
import io.spine.test.event.ProjectCreated
import io.spine.test.event.ProjectStarted
import io.spine.test.server.envelope.event.ProjectCreated as EnvelopeProjectCreated
import io.spine.test.model.filter.ModProjectTasks

/**
 * Declares three subscribers to the same event, none of which filters it.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class DuplicateEventSubscribers {

    @Subscribe
    fun on(e: ProjectCreated) = Unit

    @Subscribe
    fun update(e: ProjectCreated, context: EventContext) = Unit

    @Subscribe
    fun record(e: ProjectCreated) = Unit
}

/**
 * Declares two subscribers to each of two events.
 *
 * The subscribers to `ProjectStarted` come first when sorted by their methods,
 * though the event comes after `ProjectCreated` when sorted by its name.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class TwoEventsWithDuplicateSubscribers {

    @Subscribe
    fun on(e: ProjectCreated) = Unit

    @Subscribe
    fun record(e: ProjectCreated) = Unit

    @Subscribe
    fun archive(e: ProjectStarted) = Unit

    @Subscribe
    fun notify(e: ProjectStarted) = Unit
}

/**
 * Declares two subscribers to each of two events with the same simple name.
 *
 * Both groups of subscribers have `on(ProjectCreated)` as the first method,
 * so only the fully qualified names of the events tell the groups apart.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class SameNamedEventsWithDuplicateSubscribers {

    @Subscribe
    fun on(e: EnvelopeProjectCreated) = Unit

    @Subscribe
    fun store(e: EnvelopeProjectCreated) = Unit

    @Subscribe
    fun on(e: ProjectCreated) = Unit

    @Subscribe
    fun record(e: ProjectCreated) = Unit
}

/**
 * Declares two subscribers to the same entity state.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class DuplicateStateSubscribers {

    @Subscribe
    fun on(state: ModProjectTasks) = Unit

    @Subscribe
    fun refresh(state: ModProjectTasks, context: EventContext) = Unit
}

/**
 * Declares two subscribers to the same rejection, which do not take the rejected command.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class DuplicateRejectionSubscribers {

    @Subscribe
    fun on(r: SigCannotCreateProject) = Unit

    @Subscribe
    fun log(r: SigCannotCreateProject, context: CommandContext) = Unit
}

/**
 * Declares two subscribers to the same rejection, which take the same rejected command.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class DuplicateRejectionCommandSubscribers {

    @Subscribe
    fun on(r: SigCannotCreateProject, c: SigCreateProject) = Unit

    @Subscribe
    fun log(r: SigCannotCreateProject, c: SigCreateProject, context: CommandContext) = Unit
}

/**
 * Declares two subscribers to the same rejection, which filter it by the same value
 * and do not take the rejected command.
 */
@Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
class DuplicateFilteredRejectionSubscribers {

    @Subscribe
    fun on(@Where(field = "project_id.id", equals = "P1") r: SigCannotCreateProject) = Unit

    @Subscribe
    fun log(
        @Where(field = "project_id.id", equals = "P1") r: SigCannotCreateProject,
        context: CommandContext
    ) = Unit
}
