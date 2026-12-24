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

import com.google.common.testing.EqualsTester
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.protobuf.AnyPacker
import io.spine.server.entity.given.entity.AnEntity
import io.spine.server.entity.given.entity.NaturalNumberEntity
import io.spine.server.test.shared.LongIdAggregate
import io.spine.server.test.shared.longIdAggregate
import io.spine.test.entity.Project
import io.spine.test.entity.ProjectId
import io.spine.test.entity.project
import io.spine.test.entity.projectId
import io.spine.test.server.number.NaturalNumber
import io.spine.validation.NonValidated
import io.spine.validation.ValidationError
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`AbstractEntity` should")
internal class AbstractEntitySpec {

    @Test
    fun `throw 'InvalidEntityStateException' if state is invalid`() {
        val entity: AbstractEntity<*, NaturalNumber> = NaturalNumberEntity(0)
        val invalidNaturalNumber = newNaturalNumber(-1)

        // This should pass.
        entity.updateState(newNaturalNumber(1))

        // This should fail.
        val exception = shouldThrow<InvalidEntityStateException> {
            entity.updateState(invalidNaturalNumber)
        }
        val details = AnyPacker.unpack(exception.error().details)
        details.shouldBeInstanceOf<ValidationError>()
        details.constraintViolationList shouldHaveSize 1
    }

    @Test
    fun `allow valid state`() {
        val entity = CheckingEntity(17L)
        val state = longIdAggregate { id = entity.id }
        entity.check(state).shouldBeEmpty()
    }

    @Test
    fun `return string ID`() {
        val entity = AnEntity(1_234_567L)

        entity.idAsString() shouldBe "1234567"
        entity.idAsString() shouldBeSameInstanceAs entity.idAsString()
    }

    @Test
    fun `support equality`() {
        val id = avProjectId("88")
        val entity = AvEntity(id)
        val similarEntity = AvEntity(id)
        similarEntity.updateState(entity.state(), entity.version())

        val different = AvEntity(avProjectId("42"))
        EqualsTester().addEqualityGroup(entity, similarEntity)
            .addEqualityGroup(different)
            .testEquals()
    }

    /**
     * An entity re-exposing the `protected` state check for the assertions.
     */
    private class CheckingEntity(id: Long) : AbstractEntity<Long, LongIdAggregate>(id) {

        fun check(state: LongIdAggregate) = checkEntityState(state)
    }

    private class AvEntity(id: ProjectId) : AbstractEntity<ProjectId, Project>(id) {
        init {
            val projectId = id
            updateState(project { this.id = projectId })
        }
    }

    private fun avProjectId(value: String): ProjectId = projectId { id = value }

    private fun newNaturalNumber(value: Int): @NonValidated NaturalNumber =
        NaturalNumber.newBuilder()
            .setValue(value)
            .buildPartial()
}
