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
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.MisplacedReceptorAnnotationError
import io.spine.server.model.given.receptor.other.ReactingJavaMixin
import io.spine.server.procman.ProcessManager
import io.spine.test.procman.Project
import io.spine.test.procman.ProjectId
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import io.spine.test.procman.event.PmTaskAdded

/**
 * An interface which declares a default `@React` method.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal interface ReactingMixin {

    @React
    fun on(@Suppress("UNUSED_PARAMETER") event: PmProjectStarted): NoReaction =
        NoReaction.getDefaultInstance()
}

/**
 * An interface which inherits the default `@React` method of [ReactingMixin].
 */
internal interface ExtendedReactingMixin : ReactingMixin

/**
 * An abstract process manager which implements [ExtendedReactingMixin].
 */
internal abstract class MixinBaseProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id), ExtendedReactingMixin

/**
 * A process manager which inherits the `@React` method of [ReactingMixin] through
 * its superclass and [ExtendedReactingMixin], without overriding it.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class MixinInheritingProcess(id: ProjectId) : MixinBaseProcess(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * An interface which declares a default `@Subscribe` method.
 */
internal interface SubscribingMixin {

    @Subscribe
    fun on(@Suppress("UNUSED_PARAMETER") event: PmTaskAdded) = Unit
}

/**
 * A process manager which implements [SubscribingMixin].
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class SubscribingMixinProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id), SubscribingMixin {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * An interface which declares an abstract `@React` method with a generic parameter.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal interface Reacting<E : EventMessage> {

    @React
    fun on(event: E): NoReaction
}

/**
 * A process manager which implements [Reacting] with a `@React` method.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class GenericMixinProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id), Reacting<PmProjectStarted> {

    @React
    override fun on(event: PmProjectStarted): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}

/**
 * A process manager which implements the abstract `@React` method of [ReactingJavaMixin]
 * with a `@React` method, and inherits its `default` `@React` method.
 */
// Rejected at runtime.
@Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor")
internal class JavaMixinProcess(id: ProjectId) :
    ProcessManager<ProjectId, Project, Project.Builder>(id), ReactingJavaMixin {

    @React
    override fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}
