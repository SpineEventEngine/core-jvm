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
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps
import io.grpc.stub.StreamObserver
import io.kotest.assertions.assertSoftly
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.spine.base.Time
import io.spine.core.Event
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.server.BoundedContextBuilder
import io.spine.server.ContextSpec
import io.spine.server.delivery.CatchUpStatus.COMPLETED
import io.spine.server.event.EventStore
import io.spine.server.event.EventStreamQuery
import io.spine.server.event.copy
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.memory.InMemoryStorageFactory
import io.spine.test.delivery.NumberAdded
import io.spine.testing.SlowTest
import io.spine.testing.server.blackbox.BlackBox
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests that a catch-up reads the events with exactly the time since which it is requested.
 *
 * The event store of the test compares the time of events to the microsecond, as Datastore
 * does, and the events are stamped with nanos below the microsecond. Such a store cannot
 * tell a time from the time one nanosecond earlier.
 */
@SlowTest
@DisplayName("Catch-up, with an event store that compares the time to the microsecond, should")
internal class CatchUpStartIgTest : AbstractCatchUpIgTest() {

    override fun newStorageFactory(): StorageFactory = MicrosecondStorageFactory()

    @BeforeEach
    fun stampWithSubMicrosecondNanos() {
        Time.setProvider(WithSubMicrosecondNanos())
    }

    @AfterEach
    fun resetTime() {
        Time.resetProvider()
    }

    @Test
    fun `read the event with exactly the time since which it is requested`() {
        useDelivery(UniformAcrossAllShards.forNumber(1))
        val application = newApplication(BoundedContextBuilder.assumingTests().add(repository))
        val eventStore = application.contexts().single().eventBus().eventStore()
        BlackBox.from(application).use { box ->
            emitHistory(box, EVENTS, TARGET)
            val since = timeOfFirstEvent(eventStore)
            repository.catchUpAll(since)

            assertSoftly {
                failures.shouldBeEmpty()
                jobStatuses() shouldBe listOf(COMPLETED)
                totals(TARGET) shouldBe mapOf(TARGET to EVENTS)
            }
        }
    }

    /**
     * Returns the time of the first event received by the projection.
     */
    private fun timeOfFirstEvent(store: EventStore): Timestamp {
        val observer = memoizingObserver<Event>()
        store.read(EventStreamQuery.getDefaultInstance(), observer)
        val numberAdded = TypeName.of(NumberAdded::class.java)
        return observer.responses()
            .filter { TypeName.ofEnclosed(it.message) == numberAdded }
            .map { it.timestamp() }
            .minWith(Timestamps.comparator())
    }

    private companion object {
        const val TARGET = "target"
        const val EVENTS = 3
    }
}

/**
 * The number of nanoseconds in a microsecond.
 */
private const val NANOS_PER_MICROSECOND = 1_000

/**
 * Returns the given time rounded down to the microsecond.
 */
private fun Timestamp.toMicros(): Timestamp =
    Timestamps.fromMicros(Timestamps.toMicros(this))

/**
 * A provider of the current time with the nanos below the microsecond equal to `875`.
 *
 * The microseconds come from [Time.systemTime], so the values stay distinct and ordered.
 */
private class WithSubMicrosecondNanos : Time.Provider {

    override fun currentTime(): Timestamp =
        Timestamps.add(Time.systemTime().toMicros(), Durations.fromNanos(875))
}

/**
 * An in-memory storage factory whose event stores compare the time to the microsecond.
 */
private class MicrosecondStorageFactory(
    private val delegate: StorageFactory = InMemoryStorageFactory.newInstance()
) : StorageFactory by delegate {

    override fun createEventStore(context: ContextSpec): EventStore =
        MicrosecondEventStore(delegate.createEventStore(context))
}

/**
 * An event store that compares the time of events to the microsecond, as Datastore does.
 *
 * Passes each query to the given store, which compares the time exactly. Before that,
 * changes the time bounds of the query, so that the given store selects the same events
 * as a store comparing their time rounded down to the microsecond.
 */
private class MicrosecondEventStore(
    private val delegate: EventStore
) : EventStore by delegate {

    override fun read(request: EventStreamQuery, responseObserver: StreamObserver<Event>) {
        val query = request.copy {
            // A time is later in microseconds if it is in a later microsecond.
            if (request.hasAfter()) {
                after = Timestamps.add(
                    request.after.toMicros(),
                    Durations.fromNanos((NANOS_PER_MICROSECOND - 1).toLong())
                )
            }
            if (request.hasSince()) {
                since = request.since.toMicros()
            }
            if (request.hasBefore()) {
                before = request.before.toMicros()
            }
        }
        delegate.read(query, responseObserver)
    }
}
