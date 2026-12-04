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
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.core.tenantId
import io.spine.grpc.StreamObservers
import io.spine.server.BoundedContext
import io.spine.server.given.context.counting.NumberStats
import io.spine.server.given.context.counting.Range
import io.spine.server.given.context.counting.RangeStats
import io.spine.server.given.context.counting.command.generateNumbers
import io.spine.server.given.context.counting.createCountingContext
import io.spine.server.given.context.counting.range
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.UnsupportedRequestException
import io.spine.server.stand.given.readSideFilter
import io.spine.server.tenant.TenantAwareRunner
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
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

        /**
         * Passes the statistics of a range as they are.
         */
        private val passing: (RangeStats, ReadSideContext) -> RangeStats? = { stats, _ -> stats }

        /**
         * Tells what the read-side filter of the context does with the statistics of a range.
         */
        private var onRangeStats = passing

        @JvmStatic
        @BeforeAll
        fun initContext() {
            context = createCountingContext(
                readSideFilter<RangeStats> { stats, context -> onRangeStats(stats, context) }
            )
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

    @AfterEach
    fun passRangeStats() {
        onRangeStats = passing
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
    fun `read an internal state of its context, which the client API does not serve`() {
        val client = QueryingClient(context, RangeStats::class.java, actor)
        client.all().shouldNotBeEmpty()

        val query = TestActorRequestFactory(javaClass).query().all(RangeStats::class.java)
        shouldThrow<UnsupportedRequestException> {
            context.stand().execute(query, StreamObservers.noOpObserver())
        }
    }

    @Nested inner class
    `given a read-side filter of the context` {

        @Test
        fun `read on behalf of the actor of the given context`() {
            val reader = TestActorRequestFactory(javaClass).newActorContext()
            val readers = mutableListOf<ReadSideContext>()
            onRangeStats = { stats, context ->
                readers.add(context)
                stats
            }
            val client = QueryingClient(context, RangeStats::class.java, reader)

            client.findById(range) shouldNotBe null

            val actorContext = readers.single().actorContext
            actorContext.actor shouldBe reader.actor
            actorContext.zoneId shouldBe reader.zoneId
        }

        @Test
        fun `not return a state that the filter removes`() {
            onRangeStats = { _, _ -> null }
            val client = QueryingClient(context, RangeStats::class.java, actor)

            client.findById(range) shouldBe null
            client.all().shouldBeEmpty()
        }

        @Test
        fun `fail if the filter fails`() {
            onRangeStats = { _, _ -> error("The filter fails on purpose.") }
            val client = QueryingClient(context, RangeStats::class.java, actor)

            shouldThrow<IllegalStateException> {
                client.findById(range)
            }
        }
    }

    /**
     * Tests a client created with the name of an actor. Such a client has no tenant of
     * its own, so it reads for the current tenant.
     */
    @Nested inner class
    `in a multi-tenant context` {

        private val tenant = tenantId { value = "Tenant of the generated numbers" }
        private val reads = mutableListOf<ReadSideContext>()
        private lateinit var counting: BoundedContext
        private lateinit var client: QueryingClient<RangeStats>

        @BeforeEach
        fun generateNumbersForTenant() {
            counting = createCountingContext(
                readSideFilter<RangeStats> { stats, context ->
                    reads.add(context)
                    stats
                },
                multiTenant = true
            )
            val numbersRange = range
            val command = TestActorRequestFactory(javaClass, tenant).createCommand(
                generateNumbers {
                    count = 10
                    range = numbersRange
                }
            )
            counting.commandBus().post(command, StreamObservers.noOpObserver())
            client = QueryingClient(counting, RangeStats::class.java, actor)
        }

        @AfterEach
        fun closeContext() {
            counting.close()
        }

        @Test
        fun `read the entity states of the current tenant`() {
            val stats = TenantAwareRunner.with(tenant).evaluate { client.all() }

            stats.single().range shouldBe range
        }

        @Test
        fun `name the current tenant in its queries`() {
            TenantAwareRunner.with(tenant).evaluate { client.all() }

            reads.single().actorContext.tenantId shouldBe tenant
        }

        @Test
        fun `not read the entity states of another tenant`() {
            val another = tenantId { value = "Tenant with no numbers" }

            val stats = TenantAwareRunner.with(another).evaluate { client.all() }

            stats.shouldBeEmpty()
        }

        @Test
        fun `fail if there is no current tenant`() {
            withClue("A test that ran before may have left a current tenant on this thread.") {
                shouldThrow<IllegalStateException> {
                    client.findById(range)
                }
            }
        }
    }
}
