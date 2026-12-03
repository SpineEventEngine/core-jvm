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

import io.kotest.assertions.assertSoftly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.Identifier
import io.spine.server.aggregate.model.AggregateClass.asAggregateClass
import io.spine.server.entity.given.entity.TestAggregate
import io.spine.server.type.given.GivenEvent
import io.spine.system.server.MemoizingWriteSide
import io.spine.system.server.event.EventImported
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements the Java suite `EntityLifecycleTest`.
 */
@DisplayName("`EntityLifecycle` should")
internal class EntityLifecycleSpec {

    @Test
    fun `post the system event of an event import, which carries the imported event`() {
        val writeSide = MemoizingWriteSide.singleTenant()
        val entityId = 42
        val lifecycle = EntityLifecycle.newBuilder()
            .setEntityId(entityId)
            .setEntityType(asAggregateClass(TestAggregate::class.java))
            .setSystemWriteSide(writeSide)
            .build()
        val imported = GivenEvent.arbitrary()

        lifecycle.onEventImported(imported)

        val posted = writeSide.lastSeenEvent().message()
        posted.shouldBeInstanceOf<EventImported>()
        assertSoftly {
            posted.payload shouldBe imported
            posted.receiver.id shouldBe Identifier.pack(entityId)
            posted.entityType.javaClassName shouldBe TestAggregate::class.java.canonicalName
        }
    }
}
