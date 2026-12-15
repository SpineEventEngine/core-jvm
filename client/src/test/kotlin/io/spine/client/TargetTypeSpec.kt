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

package io.spine.client

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.client.Targets.allOf
import io.spine.client.Targets.composeTarget
import io.spine.test.client.ClProjectCreated
import io.spine.test.client.TestEntity
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Checks how the type of a target is written, and how `Target`, `Query`, and `Subscription`
 * read it.
 *
 * The clients of the earlier versions send a type URL instead of a type name.
 */
@DisplayName("The type of a target should")
internal class TargetTypeSpec {

    @Test
    fun `be written as a type name`() {
        allOf(TestEntity::class.java).type shouldBe TEST_ENTITY
        composeTarget(TestEntity::class.java, setOf("id"), null).type shouldBe TEST_ENTITY
    }

    @Nested inner class
    `be read from a type name, or from a type URL` {

        @ParameterizedTest(name = "by `Target`, if the value is `{0}`")
        @ValueSource(strings = [TEST_ENTITY, "p/$TEST_ENTITY", "type.spine.io/$TEST_ENTITY"])
        fun `by 'Target'`(value: String) {
            val target = targetOf(value)

            target.type() shouldBe TEST_ENTITY_TYPE
            target.messageClass() shouldBe TestEntity::class.java
            target.messageDescriptor().fullName shouldBe TEST_ENTITY
        }

        @ParameterizedTest(name = "by `Query`, if the value is `{0}`")
        @ValueSource(strings = [TEST_ENTITY, "p/$TEST_ENTITY", "type.spine.io/$TEST_ENTITY"])
        fun `by 'Query'`(value: String) {
            val query = Query.newBuilder()
                .setTarget(targetOf(value))
                .buildPartial()

            query.targetType() shouldBe TEST_ENTITY_TYPE
        }

        @Test
        fun `by 'Subscription', which counts all the forms of a type as one type`() {
            val topic = Topic.newBuilder()
                .addTarget(targetOf("type.spine.io/$TEST_ENTITY"))
                .addTarget(allOf(ClProjectCreated::class.java))
                .addTarget(targetOf(TEST_ENTITY))
                .addTarget(targetOf("p/$TEST_ENTITY"))
                .buildPartial()
            val subscription = Subscription.newBuilder()
                .setTopic(topic)
                .buildPartial()

            subscription.targetTypes() shouldContainExactly
                    setOf(TEST_ENTITY_TYPE, TypeName.of(ClProjectCreated::class.java))
        }
    }

    @ParameterizedTest(name = "be rejected if it is `{0}`")
    @ValueSource(strings = ["", "type.spine.io/"])
    fun `be rejected if it has no type name`(value: String) {
        val target = Target.newBuilder()
            .setType(value)
            .buildPartial()

        shouldThrow<IllegalArgumentException> {
            target.type()
        }
    }

    private companion object {

        const val TEST_ENTITY = "spine.test.queries.TestEntity"

        val TEST_ENTITY_TYPE: TypeName = TypeName.of(TestEntity::class.java)

        fun targetOf(value: String): Target = target {
            type = value
            includeAll = true
        }
    }
}
