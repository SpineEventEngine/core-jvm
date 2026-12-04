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

package io.spine.server.given

import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.given.readSideFilter
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.ProjectId
import io.spine.test.aggregate.copy

/**
 * Creates a filter that removes the state of the project with the given ID.
 */
internal fun hidingProject(id: ProjectId): ReadSideFilter<AggProject> =
    readSideFilter<AggProject> { project, _ -> if (project.id == id) null else project }

/**
 * Creates a filter that adds the given text to the name of every project.
 */
internal fun addingToName(text: String): ReadSideFilter<AggProject> =
    readSideFilter<AggProject> { project, _ -> project.copy { name += text } }

/**
 * Creates a filter that fails on the state of the project with the given ID, and passes
 * the states of other projects as they are.
 */
internal fun failingOnProject(id: ProjectId): ReadSideFilter<AggProject> =
    readSideFilter<AggProject> { project, _ ->
        check(project.id != id) { "The filter fails on purpose." }
        project
    }

/**
 * A read-side filter that remembers the contexts of its calls, and passes the states of
 * projects as they are.
 */
internal class ProjectFilterProbe : ReadSideFilter<AggProject>() {

    private val recorded = mutableListOf<ReadSideContext>()

    /**
     * The contexts of the calls, in the order of the calls.
     */
    val contexts: List<ReadSideContext> = recorded

    override fun filter(message: AggProject, context: ReadSideContext): AggProject {
        recorded.add(context)
        return message
    }
}
