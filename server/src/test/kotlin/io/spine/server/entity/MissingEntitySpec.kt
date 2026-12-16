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

package io.spine.server.entity

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldStartWith
import io.spine.core.Subscribe
import io.spine.server.BoundedContextBuilder
import io.spine.server.DefaultRepository
import io.spine.server.projection.Projection
import io.spine.server.projection.migration.MarkProjectionArchived
import io.spine.test.route.UserRegistered
import io.spine.test.storage.StgTask
import io.spine.test.storage.StgTaskId
import io.spine.test.storage.stgTaskId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The error of `RecordBasedRepository` about a missing entity should")
internal class MissingEntitySpec {

    private class NestedProjection(id: StgTaskId) :
        Projection<StgTaskId, StgTask, StgTask.Builder>(id) {

        @Subscribe
        fun on(@Suppress("UNUSED_PARAMETER") event: UserRegistered) = Unit
    }

    @Test
    fun `name the nested class of the entity`() {
        @Suppress("UNCHECKED_CAST") // The default repository of projections is record-based.
        val repository = DefaultRepository.of(NestedProjection::class.java)
                as RecordBasedRepository<StgTaskId, NestedProjection, StgTask>
        BoundedContextBuilder.assumingTests().add(repository).build().use {
            val error = shouldThrow<IllegalArgumentException> {
                repository.applyMigration(stgTaskId { id = 42 }, MarkProjectionArchived())
            }

            error.message shouldStartWith
                    "An entity `io.spine.server.entity.MissingEntitySpec.NestedProjection` with ID"
        }
    }
}
