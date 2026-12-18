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

@file:Suppress("UNUSED_PARAMETER", "unused") // The receptors are only inspected, never called.

package io.spine.server.model.given.receptor

import io.spine.core.Subscribe
import io.spine.core.Where
import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.Assign
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.DuplicateReceptorError
import io.spine.server.model.HandlerFieldFilterClashError
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.ReceptorRules
import io.spine.server.model.given.filter.FieldValuesRecorded
import io.spine.server.procman.ProcessManager
import io.spine.test.model.filter.ModProjectTasks
import io.spine.test.procman.Project
import io.spine.test.procman.ProjectId
import io.spine.test.procman.command.PmCreateProject
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import io.spine.test.procman.event.PmTaskAdded
import java.io.Serial

/**
 * Nested classes for the tests of diagnostics, most of which break the rules for receptors.
 *
 * The names of these classes in the bytecode differ from their names in the source code.
 */
internal object NestedHandlers {

    /**
     * An event subscriber which follows the rules.
     */
    class Subscriber : AbstractSubscriber() {

        @Subscribe
        internal fun on(event: PmProjectCreated) = Unit
    }

    /**
     * A process manager which declares a `@Subscribe` function.
     */
    @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
    class SubscribingProcess(id: ProjectId) :
        ProcessManager<ProjectId, Project, Project.Builder>(id) {

        @Subscribe
        fun on(event: PmTaskAdded) = Unit
    }

    /**
     * A reactor with a static accessor and a static function, both declared in
     * its companion object and annotated with `@React`.
     */
    @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
    class StaticReactor : AbstractEventReactor() {

        companion object {

            @JvmStatic
            @get:React
            val reaction: NoReaction
                get() = NoReaction.getDefaultInstance()

            @JvmStatic
            @React
            fun on(event: PmProjectStarted): NoReaction = NoReaction.getDefaultInstance()
        }
    }

    /**
     * A reactor which declares a `@React` function for its subclasses.
     */
    open class BaseReactor : AbstractEventReactor() {

        @React
        internal open fun on(event: PmProjectStarted): NoReaction = noReaction()
    }

    /**
     * A reactor which inherits a `@React` function without overriding it.
     */
    @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
    class InheritingReactor : BaseReactor()

    /**
     * An abstract reactor which declares a `@React` function.
     */
    @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Used only as a superclass.
    abstract class AbstractReactor : AbstractEventReactor() {

        @React
        internal fun on(event: PmProjectStarted): NoReaction = noReaction()
    }

    /**
     * A reactor with an abstract superclass which declares a `@React` function.
     */
    @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
    class ConcreteReactor : AbstractReactor()

    /**
     * A subscriber with two receptors of the same event.
     */
    @Suppress(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
    class DuplicateSubscriber : AbstractSubscriber() {

        @Subscribe
        internal fun on(event: PmProjectCreated) = Unit

        @Subscribe
        internal fun record(event: PmProjectCreated) = Unit
    }

    /**
     * A subscriber which filters the same event by two fields.
     */
    @Suppress(HandlerFieldFilterClashError.SUPPRESSION_ID) // Tests check the runtime error.
    class ClashingSubscriber : AbstractSubscriber() {

        @Subscribe
        internal fun onInt(
            @Where(field = "int32_value", equals = "1") event: FieldValuesRecorded
        ) = Unit

        @Subscribe
        internal fun onString(
            @Where(field = "string_value", equals = "foo") event: FieldValuesRecorded
        ) = Unit
    }

    /**
     * An assignee which filters its command.
     */
    @Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
    class FilteringAssignee : AbstractAssignee() {

        @Assign
        internal fun handle(
            @Where(field = "project_id.id", equals = "1") command: PmCreateProject
        ): PmProjectCreated = PmProjectCreated.getDefaultInstance()
    }

    /**
     * A subscriber which filters an entity state.
     */
    @Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
    class FilteringStateSubscriber : AbstractSubscriber() {

        @Subscribe
        internal fun on(
            @Where(field = "id", equals = "0") state: ModProjectTasks
        ) = Unit
    }

    /**
     * An exception which receptors may not throw.
     */
    class ImportFailure : Exception() {

        private companion object {

            @Serial
            private const val serialVersionUID: Long = 0L
        }
    }

    /**
     * A subscriber which declares a prohibited exception.
     */
    @Suppress(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
    class ThrowingSubscriber : AbstractSubscriber() {

        @Subscribe
        @Throws(ImportFailure::class)
        internal fun on(event: PmProjectCreated): Unit = throw ImportFailure()
    }

    /**
     * Declares a subscriber which filters a rejection by a field the rejection does not have.
     *
     * The class of the rejection is nested in the class generated for its file.
     */
    class UnknownFieldFilter {

        fun on(@Where(field = "missing", equals = "1") rejection: SigCannotCreateProject) = Unit
    }

    /**
     * Declares a function which takes no message.
     */
    class NoParameters {

        fun on() = Unit
    }
}
