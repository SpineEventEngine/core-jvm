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
 * Tests that a catch-up reads the events stamped exactly at the requested `since_when`.
 *
 * The event store of the test compares the time of events to the microsecond, as Datastore
 * does, and the events are stamped with nanos below the microsecond. Such a store cannot
 * tell a time from one nanosecond earlier.
 */
@SlowTest
@DisplayName("Catch-up, with an event store that compares the time to the microsecond, should")
internal class CatchUpStartIgTest : AbstractCatchUpIgTest() {

    override fun newStorageFactory(): StorageFactory = MicrosecondStorageFactory()

    @BeforeEach
    fun stampWithSubMicrosecondNanos() {
        Time.setProvider(SubMicrosecondTimeProvider())
    }

    @AfterEach
    fun resetTime() {
        Time.resetProvider()
    }

    @Test
    fun `read the event stamped exactly at the requested start time`() {
        useDelivery(UniformAcrossAllShards.forNumber(1))
        val application = newApplication(BoundedContextBuilder.assumingTests().add(repository))
        val eventStore = application.contexts().single().eventBus().eventStore()
        BlackBox.from(application).use { box ->
            // The returned time precedes the events by a minute. The test needs the exact
            // time of the first event instead.
            emitHistory(box, eventsPerTarget = EVENTS, TARGET)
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
     * Returns the time of the earliest `NumberAdded` event in the given store.
     */
    private fun timeOfFirstEvent(store: EventStore): Timestamp {
        val observer = memoizingObserver<Event>()
        store.read(EventStreamQuery.getDefaultInstance(), observer)
        val numberAdded = TypeName.of(NumberAdded::class.java)
        val earliest = observer.responses()
            .filter { it.enclosedTypeName() == numberAdded }
            .minOfWithOrNull(Timestamps.comparator()) { it.timestamp() }
        return checkNotNull(earliest) { "No `NumberAdded` events in the store." }
    }

    private companion object {
        const val TARGET = "target"
        const val EVENTS = 3
    }
}

/**
 * The number of nanoseconds in a microsecond.
 */
private const val NANOS_PER_MICROSECOND = 1_000L

/**
 * The nanos below the microsecond with which [SubMicrosecondTimeProvider] stamps the time.
 */
private const val SUB_MICROSECOND_NANOS = 875L

/**
 * Returns this time rounded down to the microsecond.
 */
private fun Timestamp.truncatedToMicros(): Timestamp =
    Timestamps.fromMicros(Timestamps.toMicros(this))

/**
 * A provider of the current time with the nanos below the microsecond equal to
 * [SUB_MICROSECOND_NANOS].
 *
 * The microseconds come from [Time.systemTime], so the values follow the system clock.
 */
private class SubMicrosecondTimeProvider : Time.Provider {

    override fun currentTime(): Timestamp =
        Timestamps.add(
            Time.systemTime().truncatedToMicros(),
            Durations.fromNanos(SUB_MICROSECOND_NANOS)
        )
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
 * Passes each query to the given store, which compares the time exactly, after changing
 * the time bounds so that the store selects the same events as one that rounds the time
 * down to the microsecond.
 */
private class MicrosecondEventStore(
    private val delegate: EventStore
) : EventStore by delegate {

    override fun read(request: EventStreamQuery, responseObserver: StreamObserver<Event>) {
        val query = request.copy {
            if (request.hasAfter()) {
                // Moves `after` to the last nanosecond of its microsecond,
                // so only the events in a later microsecond match.
                after = Timestamps.add(
                    request.after.truncatedToMicros(),
                    Durations.fromNanos(NANOS_PER_MICROSECOND - 1)
                )
            }
            if (request.hasSince()) {
                since = request.since.truncatedToMicros()
            }
            if (request.hasBefore()) {
                before = request.before.truncatedToMicros()
            }
        }
        delegate.read(query, responseObserver)
    }
}
