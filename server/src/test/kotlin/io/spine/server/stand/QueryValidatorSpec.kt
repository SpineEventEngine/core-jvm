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

package io.spine.server.stand

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.client.OrderBy.Direction.ASCENDING
import io.spine.client.Query
import io.spine.client.copy
import io.spine.client.orderBy
import io.spine.client.responseFormat
import io.spine.server.entity.given.VisibilityGuardTestEnv.HiddenRepository
import io.spine.server.stand.given.MenuRepository
import io.spine.test.entity.HiddenAggregate
import io.spine.test.stand.Menu
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Supplements the Java suite `QueryValidatorTest` with the specs of the rule for
 * the query limit, and of the type and the visibility of the query target.
 */
@DisplayName("`QueryValidator` should")
internal class QueryValidatorSpec {

    private val validator = QueryValidator(
        InMemoryTypeRegistry.newInstance().apply { register(MenuRepository()) },
        refuseInternal = true
    )
    private val queries = TestActorRequestFactory(javaClass).query()
    private val query: Query = queries.all(Menu::class.java)

    @Nested inner class
    `for an internal entity state` {

        private val registry = InMemoryTypeRegistry.newInstance().apply {
            register(HiddenRepository())
        }
        private val internalQuery = queries.all(HiddenAggregate::class.java)

        @Test
        fun `reject a query that comes through the client API`() {
            shouldThrow<UnsupportedRequestException> {
                QueryValidator(registry, refuseInternal = true).validate(internalQuery)
            }
        }

        @Test
        fun `accept a query of an entity of the context`() {
            shouldNotThrowAny {
                QueryValidator(registry, refuseInternal = false).validate(internalQuery)
            }
        }
    }

    @ParameterizedTest(name = "accept a query with the target type `{0}`")
    @ValueSource(strings = [MENU, "p/$MENU", "type.spine.io/$MENU", "type.googleapis.com/$MENU"])
    fun `accept a query with any form of the target type`(type: String) {
        val sent = query.copy {
            target = target.copy { this.type = type }
        }

        shouldNotThrowAny {
            validator.validate(sent)
        }
    }

    @Test
    fun `accept a limit with ordering`() {
        val ordering = orderBy {
            column = "uuid"
            direction = ASCENDING
        }
        val limited = query.toBuilder()
            .setFormat(responseFormat {
                limit = 5
                orderBy += ordering
            })
            .build()

        validator.validate(limited)
    }

    @Test
    fun `report a limit without ordering as a violation of the limit field`() {
        val limited = query.toBuilder()
            .setFormat(responseFormat { limit = 5 })
            .build()

        val exception = shouldThrow<InvalidRequestException> {
            validator.validate(limited)
        }

        exception.request shouldBe limited
        val violation = exception.validationError().constraintViolationList.single()
        violation.fieldPath.fieldNameList shouldContainExactly listOf("format", "limit")
    }

    private companion object {

        /**
         * The type name of [Menu].
         */
        const val MENU = "spine.test.stand.Menu"
    }
}
