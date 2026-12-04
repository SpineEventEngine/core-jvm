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

package io.spine.server.procman.model.given

import io.spine.core.Subscribe
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.ProcessManagerRepository
import io.spine.test.procman.Project
import io.spine.test.procman.ProjectId
import io.spine.test.procman.event.PmProjectCreated
import io.spine.test.procman.event.PmProjectStarted
import io.spine.test.procman.event.PmTaskAdded

/**
 * A process manager which reacts on events, as a process manager should.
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
internal class InheritingProcess(id: ProjectId) : SubscribingBaseProcess(id) {

    @React
    internal fun on(event: PmProjectCreated): NoReaction {
        alter { id = event.projectId }
        return noReaction()
    }
}
