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

package io.spine.server.query

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.grpc.StreamObservers
import io.spine.server.BoundedContext
import io.spine.server.given.context.counting.NumberStats
import io.spine.server.given.context.counting.Range
import io.spine.server.given.context.counting.RangeStats
import io.spine.server.given.context.counting.command.generateNumbers
import io.spine.server.given.context.counting.createCountingContext
import io.spine.server.given.context.counting.range
import io.spine.server.stand.UnsupportedRequestException
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`QueryingClient` should")
internal class QueryingClientSpec {

    /**
     * Prepares the environment for all the tests of this suite.
     */
    companion object {

        private val actor = QueryingClientSpec::class.simpleName!!
        private lateinit var context: BoundedContext
        private lateinit var range: Range

        @JvmStatic
        @BeforeAll
        fun initContext() {
            context = createCountingContext()
            range = range {
                minValue = -100
                maxValue = 100
            }

            val factory = TestActorRequestFactory(this::class.java)
            val cmd = factory.createCommand(generateNumbers {
                count = 100
                range = this@Companion.range
            })

            context.commandBus().post(cmd, StreamObservers.noOpObserver())
        }

        @JvmStatic
        @AfterAll
        fun shutDown() {
            context.close()
        }
    }

    @Test
    fun `fetch multiple results`() {
        val client = QueryingClient(context, NumberStats::class.java, actor)
        val stats = client.all()

        stats shouldNotBe emptySet<NumberStats>()
    }

    @Test
    fun `fetch the only one`() {
        val client = QueryingClient(context, RangeStats::class.java, actor)
        val rangeStats = client.findById(range)

        rangeStats shouldNotBe null
        rangeStats?.range shouldBe range
    }

    @Test
    fun `fetch none`() {
        val client = QueryingClient(context, RangeStats::class.java, actor)
        val nonExisting = range {
            minValue = -200
            maxValue = 200
        }
        val rangeStats = client.findById(nonExisting)

        rangeStats shouldBe null
    }

    @Test
    fun `read an 'INTERNAL' state of its context, which the client API does not serve`() {
        val client = QueryingClient(context, RangeStats::class.java, actor)
        client.all().shouldNotBeEmpty()

        val query = TestActorRequestFactory(javaClass).query().all(RangeStats::class.java)
        shouldThrow<UnsupportedRequestException> {
            context.stand().execute(query, StreamObservers.noOpObserver())
        }
    }
}
