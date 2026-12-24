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

package io.spine.server.storage

import io.kotest.matchers.shouldBe
import io.spine.core.BoundedContextNames.newName
import io.spine.server.aggregate.given.aggregate.TestAggregate
import io.spine.test.aggregate.AggProject
import io.spine.testing.ClassTest
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`StorageGroup` should")
internal class StorageGroupSpec : ClassTest<StorageGroup>(StorageGroup::class.java) {

    @Test
    fun `create a group for an entity class, named after its state type`() {
        StorageGroup.of(TestAggregate::class.java) shouldBe
                StorageGroup(TypeName.of(AggProject::class.java).value())
    }

    @Test
    fun `create a group for a Bounded Context, named after it`() {
        StorageGroup.of(newName("Billing")) shouldBe StorageGroup("Billing")
    }
}
