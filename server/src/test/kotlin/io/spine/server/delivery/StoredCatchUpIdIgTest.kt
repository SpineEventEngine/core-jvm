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

package io.spine.server.delivery

import com.google.protobuf.Timestamp
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.server.delivery.CatchUpMessages.started
import io.spine.server.delivery.CatchUpStatus.COMPLETED
import io.spine.server.delivery.CatchUpStatus.STARTED
import io.spine.server.delivery.given.CounterView
import io.spine.server.delivery.given.RecordingInboxStorage
import io.spine.server.delivery.given.TestCatchUpJobs.catchUpJob
import io.spine.server.delivery.given.TestCatchUpJobs.writeJob
import io.spine.server.singleTenantContext
import io.spine.system.server.SystemBoundedContexts.systemOf
import io.spine.testing.SlowTest
import io.spine.testing.server.TestEventFactory
import io.spine.testing.server.blackbox.BlackBox
import io.spine.type.TypeName
import kotlin.jvm.optionals.getOrNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Tests a catch-up that was started before an upgrade of the framework, and goes on after it.
 *
 * The ID of a catch-up job has the type of the projection state. The earlier versions wrote it
 * as a type URL. The ID is a part of the record key of the job, so the job must keep it as is.
 *
 * The test stores a job that has handled its request, but has not sent the start signals yet.
 * Then it posts the event that the job handles next.
 */
@SlowTest
@DisplayName("Catch-up with a stored ID should")
internal class StoredCatchUpIdIgTest : AbstractCatchUpIgTest() {

    private val inboxStorage = RecordingInboxStorage()

    @ParameterizedTest(name = "`{0}`")
    @ValueSource(
        strings = [
            COUNTER_TYPE,
            "p/$COUNTER_TYPE",
            "type.spine.io/$COUNTER_TYPE",
            "type.googleapis.com/$COUNTER_TYPE"
        ]
    )
    fun `go on under the same ID, whatever the form of the type in it`(storedType: String) {
        useDelivery(ShardByTypeText) { it.setInboxStorage(inboxStorage) }
        val builder = singleTenantContext("StoredCatchUpId") { add(repository) }
        val application = newApplication(builder)
        val systemBus = systemOf(application.contexts().single()).eventBus()

        BlackBox.from(application).use { box ->
            val since = emitHistory(box, EVENTS_PER_TARGET, FIRST, SECOND)
            val job = startedJob(storedType, since)
            writeJob(delivery().catchUpStorage(), job)

            shouldThrow<CatchUpAlreadyStartedException> {
                repository.catchUp(since, setOf(FIRST))
            }

            CounterView.changeWeightTo(10)
            systemBus.post(
                TestEventFactory.newInstance(javaClass).createEvent(started(job.id))
            )

            assertSoftly {
                failures.shouldBeEmpty()
                jobStatuses() shouldBe listOf(COMPLETED)
                val stored = stored(job.id)
                stored?.status shouldBe COMPLETED
                withClue("The shard of the inboxes of the instances") {
                    stored?.affectedShardList.orEmpty() shouldContainExactly
                            shardsOfCounters()
                }
                totals(FIRST, SECOND) shouldBe mapOf(FIRST to 50, SECOND to 50)
                undelivered().shouldBeEmpty()
            }

            CounterView.changeWeightTo(100)
            val next = repository.catchUp(since, setOf(FIRST, SECOND))

            assertSoftly {
                failures.shouldBeEmpty()
                next.projectionType shouldBe COUNTER_TYPE
                stored(next)?.status shouldBe COMPLETED
                totals(FIRST, SECOND) shouldBe mapOf(FIRST to 500, SECOND to 500)
                undelivered().shouldBeEmpty()
            }
        }
    }

    private fun stored(id: CatchUpId): CatchUp? =
        delivery().catchUpStorage().readJob(id).getOrNull()

    /**
     * Returns the indexes of the shards that received messages to [CounterView]s.
     */
    private fun shardsOfCounters(): List<Int> =
        inboxStorage.messagesSent()
            .filter { it.inboxId.typeName == COUNTER_TYPE }
            .map { it.shardIndex().index }
            .distinct()

    /**
     * Assigns the shards by the text of the type, as a strategy of a user may do.
     */
    private object ShardByTypeText : DeliveryStrategy() {

        private const val SHARDS = 16

        override fun indexFor(entityId: Any, entityStateType: TypeName): ShardIndex {
            val index = Math.floorMod(entityStateType.value().hashCode(), SHARDS)
            return newIndex(index, SHARDS)
        }

        override fun shardCount(): Int = SHARDS
    }

    private companion object {

        const val FIRST = "first"
        const val SECOND = "second"
        const val EVENTS_PER_TARGET = 5

        /**
         * The name of the state type of [CounterView].
         *
         * It is a literal, so the test does not depend on the code that obtains the name.
         */
        const val COUNTER_TYPE = "spine.test.delivery.DCounter"

        /**
         * Creates the state of a job that catches up [FIRST] and [SECOND], and has handled
         * the request.
         *
         * @param storedType The type of the projection state, as written in the ID of the job.
         */
        fun startedJob(storedType: String, since: Timestamp): CatchUp =
            catchUpJob(
                CounterView.projectionType(), STARTED, since, listOf<Any>(FIRST, SECOND)
            ).copy {
                id = id.copy { projectionType = storedType }
                request = request.copy { eventType += "spine.test.delivery.NumberAdded" }
                whenLastRead = since
            }
    }
}
