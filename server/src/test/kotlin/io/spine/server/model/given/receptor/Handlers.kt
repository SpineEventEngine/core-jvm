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

package io.spine.server.model.given.receptor

import io.spine.base.CommandMessage
import io.spine.base.EventMessage
import io.spine.core.ContractFor
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.SingleCommandAssignee
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.projection.Projection
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.command.AggCreateProject
import io.spine.test.aggregate.event.AggProjectCreated
import io.spine.test.procman.ProjectId
import io.spine.test.procman.command.PmCreateProject
import io.spine.test.procman.command.PmStartProject
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.aggregate.ProjectId as AggProjectId
import io.spine.test.projection.Project as ProjectView
import io.spine.test.projection.ProjectId as ProjectViewId

/**
 * An aggregate which handles a command, as an aggregate should.
 */
internal class AssigningAggregate(id: AggProjectId) :
    Aggregate<AggProjectId, AggProject, AggProject.Builder>(id) {

    @Assign
    internal fun handle(command: AggCreateProject): AggProjectCreated {
        alter { id = command.projectId }
        return AggProjectCreated.newBuilder()
            .setProjectId(command.projectId)
            .build()
    }
}

/**
 * An aggregate which declares a `@Subscribe` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class SubscribingAggregate(id: AggProjectId) :
    Aggregate<AggProjectId, AggProject, AggProject.Builder>(id) {

    @Subscribe
    internal fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated) = Unit
}

/**
 * A projection which declares a `@React` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class ReactingProjection(id: ProjectViewId) :
    Projection<ProjectViewId, ProjectView, ProjectView.Builder>(id) {

    @React
    internal fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated): NoReaction =
        NoReaction.getDefaultInstance()
}

/**
 * An event reactor which declares an `@Assign` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class AssigningReactor : AbstractEventReactor() {

    @Assign
    internal fun handle(command: PmCreateProject): PmProjectCreated =
        projectCreated(command.projectId)
}

/**
 * An event subscriber which declares a `@Command` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class CommandingSubscriber : AbstractSubscriber() {

    @Command
    internal fun on(event: PmProjectCreated): PmStartProject =
        PmStartProject.newBuilder()
            .setProjectId(event.projectId)
            .build()
}

/**
 * A command assignee which declares a `@Subscribe` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class SubscribingAssignee : AbstractAssignee() {

    @Subscribe
    internal fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated) = Unit
}

/**
 * A commander which declares a `@React` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class ReactingCommander : AbstractCommander() {

    @React
    internal fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated): NoReaction =
        NoReaction.getDefaultInstance()
}

/**
 * A commander which declares an `@Assign` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class AssigningCommander : AbstractCommander() {

    @Assign
    internal fun handle(command: PmCreateProject): PmProjectCreated =
        projectCreated(command.projectId)
}

/**
 * An abstract command assignee which declares a contract marked with `@Assign` too.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Used only as a superclass.
internal abstract class AssigneeContract : AbstractAssignee() {

    @Assign
    @ContractFor(handler = Assign::class)
    protected abstract fun handle(command: PmCreateProject): PmProjectCreated
}

/**
 * A command assignee which overrides the contract of its superclass, marked with
 * `@Assign` too, with an `@Assign` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class AnnotatedContractAssignee : AssigneeContract() {

    @Assign
    override fun handle(command: PmCreateProject): PmProjectCreated =
        projectCreated(command.projectId)
}

/**
 * A command assignee which implements the generic contract of [SingleCommandAssignee]
 * with an `@Assign` method.
 */
internal class SingleAssignee : SingleCommandAssignee<PmCreateProject>() {

    @Assign
    override fun handle(command: PmCreateProject): Iterable<EventMessage> =
        listOf(projectCreated(command.projectId))
}

/**
 * An abstract command assignee which declares a generic contract for `@Assign` methods.
 */
internal abstract class GenericContract<C : CommandMessage> : AbstractAssignee() {

    @ContractFor(handler = Assign::class)
    protected abstract fun handle(command: C): PmProjectCreated
}

/**
 * An abstract command assignee which binds the type parameter of [GenericContract].
 */
internal abstract class BoundContract : GenericContract<PmCreateProject>()

/**
 * A command assignee which implements the contract of [GenericContract]
 * bound by its superclass.
 */
internal class BoundContractAssignee : BoundContract() {

    @Assign
    override fun handle(command: PmCreateProject): PmProjectCreated =
        projectCreated(command.projectId)
}

private fun projectCreated(id: ProjectId): PmProjectCreated =
    PmProjectCreated.newBuilder()
        .setProjectId(id)
        .build()

/**
 * A projection which annotates the setter of a property with `@Subscribe`.
 *
 * The setter takes one event and returns nothing, as a subscriber does.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal class SubscribingSetterProjection(id: ProjectViewId) :
    Projection<ProjectViewId, ProjectView, ProjectView.Builder>(id) {

    @set:Subscribe
    var lastEvent: PmProjectCreated = PmProjectCreated.getDefaultInstance()
}

/**
 * An event reactor declared as an object, whose `@React` function is annotated
 * with [JvmStatic], and so is compiled to a `static` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal object StaticReactor : AbstractEventReactor() {

    @JvmStatic
    @React
    fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectCreated): NoReaction =
        NoReaction.getDefaultInstance()
}

/**
 * An event reactor declared as an object, which annotates the getter of a property
 * with `@React`, and the property with [JvmStatic].
 *
 * The getter is compiled to a `static` method.
 */
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
internal object StaticGetterReactor : AbstractEventReactor() {

    @JvmStatic
    @get:React
    val reaction: NoReaction
        get() = NoReaction.getDefaultInstance()
}
