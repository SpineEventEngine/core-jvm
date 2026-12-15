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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.server.aggregate.model.AggregateClass.asAggregateClass
import io.spine.server.entity.given.entity.TestAggregate
import io.spine.server.type.given.GivenEvent
import io.spine.system.server.ConstraintViolated
import io.spine.system.server.MemoizingWriteSide
import io.spine.testing.core.given.GivenVersion
import io.spine.validation.ValidationError
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements the Java suite `EntityLifecycleTest` with the spec of reporting an invalid entity.
 */
@DisplayName("`EntityLifecycle` should")
internal class EntityLifecycleSpec {

    @Test
    fun `report an invalid entity with its version`() {
        val writeSide = MemoizingWriteSide.singleTenant()
        val lifecycle = EntityLifecycle.newBuilder()
            .setEntityId("invalid-entity")
            .setEntityType(asAggregateClass(TestAggregate::class.java))
            .setSystemWriteSide(writeSide)
            .build()
        val lastMessage = GivenEvent.arbitrary().messageId()
        val version = GivenVersion.withNumber(5)

        lifecycle.onInvalidEntity(
            lastMessage,
            lastMessage,
            ValidationError.getDefaultInstance(),
            version
        )

        val violated = writeSide.lastSeenEvent()
            .message()
            .shouldBeInstanceOf<ConstraintViolated>()
        violated.entity.version shouldBe version
    }
}
