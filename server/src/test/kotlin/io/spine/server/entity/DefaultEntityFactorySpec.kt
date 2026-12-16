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
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.spine.server.model.ModelError
import io.spine.test.entity.Project
import io.spine.test.entity.ProjectId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks the diagnostics of [DefaultEntityFactory].
 *
 * Supplements [DefaultEntityFactoryTest].
 */
@DisplayName("`DefaultEntityFactory` should name a nested class as the source code does")
internal class DefaultEntityFactorySpec {

    private val spec = "io.spine.server.entity.DefaultEntityFactorySpec"
    private val idType = "io.spine.test.entity.ProjectId"

    @Suppress("UNUSED_PARAMETER") // The constructor is only inspected, never called.
    private class NoIdConstructor(id: ProjectId, other: String) :
        AbstractEntity<ProjectId, Project>(id)

    private class WithIdConstructor(id: ProjectId) : AbstractEntity<ProjectId, Project>(id)

    private class WithDefaultConstructor : AbstractEntity<ProjectId, Project>()

    /** An entity with the default constructor, which does not extend [AbstractEntity]. */
    private class NotAbstractEntity : Entity<ProjectId, Project>
    by WithIdConstructor(ProjectId.getDefaultInstance())

    private class OtherId

    @Test
    fun `when an entity has no suitable constructor`() {
        val factory = DefaultEntityFactory(NoIdConstructor::class.java)

        val error = shouldThrow<ModelError> { factory.create(ProjectId.getDefaultInstance()) }

        error.message shouldStartWith "The entity class `$spec.NoIdConstructor` must have" +
                " either a constructor which accepts `$idType` as a single parameter,"
    }

    @Test
    fun `when an entity cannot accept an ID after it is created`() {
        val factory = DefaultEntityFactory(NotAbstractEntity::class.java)

        val error = shouldThrow<ModelError> { factory.create(ProjectId.getDefaultInstance()) }

        error.message shouldStartWith "The entity class `$spec.NotAbstractEntity`" +
                " is not assignable from `io.spine.server.entity.AbstractEntity`"
        error.message shouldContain "which accepts the ID class `$idType` as"
    }

    @Test
    fun `when an ID does not match the constructor of an entity`() {
        val factory = DefaultEntityFactory(WithIdConstructor::class.java)

        val error = shouldThrow<IllegalArgumentException> { factory.create(OtherId()) }

        error.message shouldBe "Argument type mismatch: expected `$idType`," +
                " but was `$spec.OtherId`. Check for message routing mistakes."
    }

    @Test
    fun `when an ID does not match an entity with the default constructor`() {
        val factory = DefaultEntityFactory(WithDefaultConstructor::class.java)

        val error = shouldThrow<IllegalArgumentException> { factory.create(OtherId()) }

        error.message shouldStartWith "`setId()` argument type mismatch: expected `$idType`," +
                " but was: `$spec.OtherId`."
    }
}
