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

import io.spine.base.EventMessage
import io.spine.core.Subscribe
import io.spine.server.command.Command
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.given.receptor.other.PackagePrivateReactors
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.ProcessManagerRepository
import io.spine.test.procman.Project
import io.spine.test.procman.ProjectId
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import io.spine.test.procman.event.PmTaskAdded

/**
 * A process manager which reacts to events, as a process manager should.
 */
internal class ReactingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@Subscribe` method next to a `@React` one.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SubscribingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }

    @Subscribe
    fun on(event: PmTaskAdded) {
        alter { addTask(event.task) }
    }
}

/**
 * The repository of [SubscribingProcess]es.
 */
internal class SubscribingProcessRepository :
    ProcessManagerRepository<ProjectId, SubscribingProcess, Project>()

/**
 * A process manager which declares only `@Subscribe` methods, an `internal` and
 * a `private` one.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SubscribersOnlyProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @Subscribe
    internal fun on(event: PmProjectCreated) {
        alter { id = event.projectId }
    }

    // The process manager never calls it, as the tests show.
    @Suppress("unused")
    @Subscribe
    private fun on(event: PmTaskAdded) {
        alter { addTask(event.task) }
    }
}

/**
 * An abstract process manager which declares a `@Subscribe` method.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal abstract class SubscribingBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @Subscribe
    fun on(event: PmProjectStarted) {
        alter {
            id = event.projectId
            status = Project.Status.STARTED
        }
    }
}

/**
 * A process manager which inherits a `@Subscribe` method from its superclass.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SubscriberInheritingProcess(id: ProjectId) : SubscribingBaseProcess(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@React` method for its subclasses.
 *
 * The class is not abstract, since an abstract class cannot declare receptors.
 * Its subclasses call the method only if they override it with a `@React` method.
 */
internal open class ReactingBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    internal open fun on(event: PmProjectStarted): NoReaction {
        alter {
            id = event.projectId
            status = Project.Status.STARTED
        }
        return noReaction()
    }
}

/**
 * A process manager which inherits a `@React` method without overriding it.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class ReactorInheritingProcess(id: ProjectId) : ReactingBaseProcess(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides the `@React` method of its superclass
 * with a `@React` method.
 */
internal class ReactorOverridingProcess(id: ProjectId) : ReactingBaseProcess(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * A process manager which overrides the `internal` `@React` method of its superclass
 * with a `public` `@React` method.
 *
 * The Kotlin compiler gives the names of `internal` methods a suffix, so the two methods
 * have different names in the bytecode.
 */
internal class ReactorWideningProcess(id: ProjectId) : ReactingBaseProcess(id) {

    @React
    public override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * A process manager which declares a `@React` method whose name differs from that of
 * the inherited `@React` method only after a `$` sign.
 *
 * The method does not override the inherited one, so the latter is never called.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class DollarNamedReactorProcess(id: ProjectId) : ReactingBaseProcess(id) {

    @React
    @Suppress("FunctionName", "FunctionNaming") // The `$` sign is the point of the test.
    fun `on$other`(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * A process manager which declares an `internal` `@React` method whose name has
 * a `$` sign, for its subclasses.
 */
internal open class DollarReactingBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    @Suppress("FunctionName", "FunctionNaming") // The `$` sign is the point of the test.
    internal open fun `on$custom`(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides the `internal` `@React` method of its superclass,
 * whose name has a `$` sign, with a `public` `@React` method.
 *
 * In the bytecode, the name of the overridden method is the name from the source code,
 * followed by a `$` sign and the suffix that the Kotlin compiler adds to `internal` methods.
 */
internal class DollarReactorWideningProcess(id: ProjectId) : DollarReactingBaseProcess(id) {

    @React
    @Suppress("FunctionName", "FunctionNaming") // The `$` sign is the point of the test.
    public override fun `on$custom`(event: PmProjectStarted): NoReaction =
        super.`on$custom`(event)
}

/**
 * A process manager which declares a `@React` method accepting an event of
 * the type parameter, for its subclasses.
 */
internal open class GenericReactingBaseProcess<E : EventMessage>(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    open fun on(@Suppress("UNUSED_PARAMETER") event: E): NoReaction = noReaction()
}

/**
 * A process manager which overrides the generic `@React` method of its superclass
 * with a `@React` method.
 */
internal class GenericReactorOverridingProcess(id: ProjectId) :
    GenericReactingBaseProcess<PmProjectStarted>(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * An abstract process manager which declares `@React` methods: an abstract one,
 * an `open` one, and a `final` one.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal abstract class AbstractReactingBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    abstract fun on(event: PmProjectStarted): NoReaction

    @React
    open fun on(event: PmTaskAdded): NoReaction {
        alter { addTask(event.task) }
        return noReaction()
    }

    @React
    fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides the abstract and the `open` `@React` methods
 * of its abstract superclass with `@React` methods.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class AbstractReactorOverridingProcess(id: ProjectId) :
    AbstractReactingBaseProcess(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction {
        alter { status = Project.Status.STARTED }
        return noReaction()
    }

    @React
    override fun on(event: PmTaskAdded): NoReaction = super.on(event)
}

/**
 * A process manager which implements the abstract `@React` method of its abstract
 * superclass, and inherits the `open` and the `final` ones without overriding them.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class AbstractReactorInheritingProcess(id: ProjectId) :
    AbstractReactingBaseProcess(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction {
        alter { status = Project.Status.STARTED }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@Subscribe` method hidden from Java code.
 *
 * The Kotlin compiler marks a method annotated with [JvmSynthetic] as synthetic, as it
 * marks the methods it generates.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SyntheticSubscribingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @JvmSynthetic
    @Subscribe
    fun on(event: PmTaskAdded) {
        alter { addTask(event.task) }
    }
}

/**
 * A process manager which reacts to an event in a method hidden from Java code.
 */
internal class SyntheticReactingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @JvmSynthetic
    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides the `@React` method of its superclass
 * with a `@React` method hidden from Java code.
 */
internal class SyntheticReactorOverridingProcess(id: ProjectId) : ReactingBaseProcess(id) {

    @JvmSynthetic
    @React
    override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * A process manager which declares a `@React` method with the signature of
 * the package-private `@React` method of its superclass from another package.
 *
 * The method does not override the package-private one, so the latter is never called.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class CrossPackageReactingProcess(id: ProjectId) :
    PackagePrivateReactors.ReactingBase(id) {

    @React
    fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides a package-private `@React` method of a superclass
 * from another package, which a class of that package made `public`.
 */
internal class WidenedPackageReactorProcess(id: ProjectId) :
    PackagePrivateReactors.WideningBase(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}

/**
 * A process manager which declares a `private` `@React` method.
 *
 * A subclass cannot override the method, so it is never called for the subclass.
 */
internal open class PrivateReactorBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    // The process manager never calls it, as the tests show.
    @Suppress("unused")
    @React
    private fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@React` method with the same signature as
 * the `private` one of its superclass.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class PrivateReactorShadowingProcess(id: ProjectId) : PrivateReactorBaseProcess(id) {

    @React
    internal fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@React` method accepting any event,
 * for its subclasses.
 */
internal open class BroadReactingBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    internal open fun on(@Suppress("UNUSED_PARAMETER") event: EventMessage): NoReaction =
        noReaction()
}

/**
 * A process manager which overloads the `@React` method of its superclass
 * with a narrower parameter, rather than overriding it.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class NarrowReactingProcess(id: ProjectId) : BroadReactingBaseProcess(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which declares a `@React` function in its companion object
 * and annotates it with [JvmStatic].
 *
 * The function is compiled to a `static` method of the process manager class too,
 * which carries the same annotations.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class StaticReactingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    companion object {

        @JvmStatic
        @React
        fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectStarted): NoReaction =
            NoReaction.getDefaultInstance()
    }
}

/**
 * A process manager which annotates the getter of a property with `@React`.
 *
 * The getter returns a reaction, as a reactor does.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class ReactingGetterProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @get:React
    val reaction: NoReaction
        get() = NoReaction.getDefaultInstance()
}

/**
 * A process manager with a static function annotated with both `@React` and `@Subscribe`.
 *
 * Apart from having two receptor annotations, the function is static, and process managers
 * do not support `@Subscribe`.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class StaticSubscribingProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    companion object {

        @JvmStatic
        @React
        @Subscribe
        fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectStarted): NoReaction =
            NoReaction.getDefaultInstance()
    }
}

/**
 * A process manager which declares a method with two receptor annotations, both supported
 * by process managers, next to a `@Subscribe` method.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SeveralReceptorsProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    @Command
    internal fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }

    @Subscribe
    internal fun on(event: PmTaskAdded) {
        alter { addTask(event.task) }
    }
}

/**
 * An abstract process manager which declares a method with two receptor annotations.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal abstract class SeveralReceptorsBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id) {

    @React
    @Command
    internal open fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which overrides a method with two receptor annotations,
 * repeating only `@React`.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SeveralReceptorsInheritingProcess(id: ProjectId) :
    SeveralReceptorsBaseProcess(id) {

    @React
    override fun on(event: PmProjectStarted): NoReaction = super.on(event)
}
