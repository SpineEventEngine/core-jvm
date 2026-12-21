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
import io.spine.test.delivery.numberAdded
import io.spine.testing.SlowTest
import io.spine.testing.server.blackbox.BlackBox
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests a catch-up with an event store that compares the time of events to the microsecond,
 * as Datastore does.
 *
 * The events are stamped with nanos below the microsecond. Such a store cannot tell a time
 * from one nanosecond earlier, nor the events of one microsecond from one another.
 */
@SlowTest
@DisplayName("Catch-up, with an event store that compares the time to the microsecond, should")
internal class CatchUpOnMicrosecondStoreIgTest : AbstractCatchUpIgTest() {

    override fun newStorageFactory(): StorageFactory = MicrosecondStorageFactory()

    @AfterEach
    fun resetTime() {
        Time.resetProvider()
    }

    @Test
    fun `read the event stamped exactly at the requested start time`() {
        Time.setProvider(SubMicrosecondTimeProvider())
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

    @Test
    fun `read the events of one microsecond split between pages`() {
        // Each page starts at a microsecond and holds all its 3 events, plus 2 events of
        // the next microsecond. So a page ends in the middle of a microsecond, with more
        // than one event of this microsecond on the page.
        assertCatchesUpPageByPage(pageSize = 5, microseconds = 4, eventsPerMicrosecond = 3)
    }

    @Test
    fun `read the events of one microsecond that do not fit a page`() {
        assertCatchesUpPageByPage(pageSize = 5, microseconds = 2, eventsPerMicrosecond = 7)
    }

    /**
     * Asserts that a catch-up reads all the events stamped with several microseconds,
     * reading them page by page.
     *
     * @param pageSize The size of a page read by the catch-up.
     * @param microseconds The number of microseconds that stamp the events.
     * @param eventsPerMicrosecond The number of events stamped with each microsecond.
     */
    private fun assertCatchesUpPageByPage(
        pageSize: Int,
        microseconds: Int,
        eventsPerMicrosecond: Int
    ) {
        useDelivery(UniformAcrossAllShards.forNumber(1)) { builder ->
            builder.setCatchUpPageSize(pageSize)
        }
        val application = newApplication(BoundedContextBuilder.assumingTests().add(repository))
        BlackBox.from(application).use { box ->
            val since = Timestamps.subtract(Time.systemTime(), Durations.fromMinutes(1))
            val clock = SameMicrosecondClock(since)
            Time.setProvider(clock)
            repeat(microseconds) {
                clock.nextMicrosecond()
                repeat(eventsPerMicrosecond) {
                    box.receivesEvent(numberAdded { calculatorId = TARGET })
                }
            }
            // Back to the system clock, for which the events are a minute old. So the catch-up
            // reads them page by page while `IN_PROGRESS`, not all at once after
            // the turbulence period.
            Time.resetProvider()
            repository.catchUpAll(since)

            assertSoftly {
                failures.shouldBeEmpty()
                jobStatuses() shouldBe listOf(COMPLETED)
                totals(TARGET) shouldBe mapOf(TARGET to microseconds * eventsPerMicrosecond)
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
 * A provider of the current time within a microsecond chosen by the test.
 *
 * Within a microsecond, each value is one nanosecond later than the previous one,
 * so the values are distinct and ordered, like those of several nodes whose clocks stamp
 * the same microsecond. [nextMicrosecond] moves the clock to the next microsecond.
 *
 * The provider is thread-safe, as the delivery may ask for the time from other threads.
 *
 * @param start The time to start from. The values begin with the microsecond after it.
 */
private class SameMicrosecondClock(start: Timestamp) : Time.Provider {

    private var micros = Timestamps.toMicros(start)

    /**
     * The nanos of the next value. Starts past the microsecond,
     * so that [nextMicrosecond] is called before the first value.
     */
    private var nanos = NANOS_PER_MICROSECOND

    /**
     * Moves the clock to the start of the next microsecond.
     */
    @Synchronized
    fun nextMicrosecond() {
        micros++
        nanos = 0
    }

    @Synchronized
    override fun currentTime(): Timestamp {
        check(nanos < NANOS_PER_MICROSECOND) {
            "The clock is past microsecond `$micros`. Call `nextMicrosecond()` first."
        }
        val time = Timestamps.add(Timestamps.fromMicros(micros), Durations.fromNanos(nanos))
        nanos++
        return time
    }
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
