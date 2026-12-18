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

package io.spine.server.event.store;

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Timestamp;
import io.spine.core.ActorContext;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.core.Origin;
import io.spine.core.TenantId;
import io.spine.environment.Tests;
import io.spine.grpc.MemoizingObserver;
import io.spine.server.Application;
import io.spine.server.BoundedContext;
import io.spine.server.BoundedContextBuilder;
import io.spine.server.ServerEnvironment;
import io.spine.server.event.EventFilter;
import io.spine.server.event.EventStore;
import io.spine.server.event.EventStreamQuery;
import io.spine.server.event.given.EventStoreTestEnv.ResponseObserver;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.memory.InMemoryStorageFactory;
import io.spine.server.type.given.GivenEvent;
import io.spine.test.event.TaskAdded;
import io.spine.testing.SlowTest;
import io.spine.type.TypeName;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.util.concurrent.Uninterruptibles.sleepUninterruptibly;
import static com.google.protobuf.util.Timestamps.add;
import static com.google.protobuf.util.Timestamps.subtract;
import static io.spine.base.Time.currentTime;
import static io.spine.grpc.StreamObservers.memoizingObserver;
import static io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR;
import static io.spine.protobuf.Durations2.seconds;
import static io.spine.server.event.given.EventStoreTestEnv.assertDone;
import static io.spine.server.event.given.EventStoreTestEnv.projectCreated;
import static io.spine.server.event.given.EventStoreTestEnv.taskAdded;
import static io.spine.testing.TestValues.random;
import static java.time.Duration.ofMillis;
import static java.util.concurrent.CompletableFuture.allOf;
import static java.util.concurrent.CompletableFuture.runAsync;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * An abstract base for the tests of the {@link EventStore} of a Bounded Context.
 *
 * <p>Storage implementations override {@link #storageFactory()} to run the tests over
 * their storages.
 */
@DisplayName("`EventStore` should")
public abstract class DefaultEventStoreTest {

    private BoundedContext context;

    /**
     * The application of the {@link #context}, closed after each test.
     */
    private Application application;
    private EventStore eventStore;
    private ExecutorService executor;

    /**
     * The storage factory of the test, created on the first call to {@link #storageFactory()}.
     */
    private @MonotonicNonNull StorageFactory inMemoryStorage;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(64);
        var storage = storageFactory();
        var environment = ServerEnvironment.newBuilder()
                .under(Tests.class, env -> env.use(storage))
                .build();
        application = Application.newBuilder()
                .setServerEnvironment(environment)
                .add(BoundedContextBuilder.assumingTests())
                .build();
        context = application.contexts()
                             .get(0);
        eventStore = context.eventBus().eventStore();
    }

    /**
     * Obtains the storage factory with which the context of the test creates its event store.
     *
     * <p>Returns an in-memory factory by default. Storage implementations override this method
     * to run the tests over their storages. The application of a test closes the factory after
     * the test, together with the server environment that holds it.
     */
    protected StorageFactory storageFactory() {
        if (inMemoryStorage == null) {
            inMemoryStorage = InMemoryStorageFactory.newInstance();
        }
        return inMemoryStorage;
    }

    @AfterEach
    void tearDown() {
        application.close();
        executor.shutdownNow();
    }

    @Nested
    @DisplayName("read events by")
    class ReadEventsBy {

        /**
         * The number of nanoseconds in a microsecond.
         */
        private static final int NANOS_PER_MICROSECOND = 1_000;

        /**
         * The nanos below the microsecond of the time since which the events are read.
         */
        private static final int SUB_MICROSECOND_NANOS = 875;

        @Test
        @DisplayName("time bounds")
        void timeBounds() {
            var delta = seconds(111);
            var present = currentTime();
            var past = subtract(present, delta);
            var future = add(present, delta);

            var eventInPast = projectCreated(past);
            var eventInPresent = projectCreated(present);
            var eventInFuture = projectCreated(future);

            eventStore.append(eventInPast);
            eventStore.append(eventInPresent);
            eventStore.append(eventInFuture);

            var query = EventStreamQuery.newBuilder()
                    .setAfter(past)
                    .setBefore(future)
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            Collection<Event> resultEvents = observer.getEvents();

            assertDone(done);
            assertThat(resultEvents).hasSize(1);
            var event = resultEvents.iterator().next();
            assertEquals(eventInPresent, event);
        }

        @Test
        @DisplayName("an inclusive lower time bound, with the events at this time")
        void sinceBound() {
            var delta = seconds(111);
            var present = withSubMicrosecondNanos(currentTime());
            var past = subtract(present, delta);
            var future = add(present, delta);

            var eventInPast = projectCreated(past);
            var eventInPresent = projectCreated(present);
            var eventInFuture = projectCreated(future);

            eventStore.append(eventInPast);
            eventStore.append(eventInPresent);
            eventStore.append(eventInFuture);

            var query = EventStreamQuery.newBuilder()
                    .setSince(present)
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            Collection<Event> resultEvents = observer.getEvents();

            assertDone(done);
            assertThat(resultEvents)
                    .containsExactly(eventInPresent, eventInFuture);
        }

        /**
         * Returns the given time with the nanos below the microsecond set to
         * {@link #SUB_MICROSECOND_NANOS}.
         *
         * <p>Some storages keep the time precise only to the microsecond. Such nanos let
         * the test check that a storage still reads the events with exactly the given time.
         */
        private static Timestamp withSubMicrosecondNanos(Timestamp time) {
            var nanos = time.getNanos();
            return time.toBuilder()
                       .setNanos(nanos - nanos % NANOS_PER_MICROSECOND + SUB_MICROSECOND_NANOS)
                       .build();
        }

        @Test
        @DisplayName("time bounds and limit")
        void timeBoundsAndLimit() {
            var delta = seconds(222);
            var present = currentTime();
            var past = subtract(present, delta);
            var longPast = subtract(past, delta);
            var future = add(present, delta);

            var eventInPast = projectCreated(past);
            var eventInPresent = projectCreated(present);
            var eventInFuture = projectCreated(future);

            eventStore.append(eventInPast);
            eventStore.append(eventInPresent);
            eventStore.append(eventInFuture);

            var expectedSize = 1;
            var query = EventStreamQuery.newBuilder()
                    .setAfter(longPast)
                    .setBefore(future)
                    .setLimit(limitOf(expectedSize))
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            Collection<Event> resultEvents = observer.getEvents();

            assertDone(done);
            assertThat(resultEvents).hasSize(expectedSize);
            var actualEvent = resultEvents.iterator().next();
            assertEquals(eventInPast, actualEvent);
        }

        @Test
        @DisplayName("type")
        void type() {
            var now = currentTime();

            var taskAdded1 = taskAdded(now);
            var projectCreated = projectCreated(now);
            var taskAdded2 = taskAdded(now);

            eventStore.append(taskAdded1);
            eventStore.append(projectCreated);
            eventStore.append(taskAdded2);

            var taskAddedType = EventFilter.newBuilder()
                    .setEventType(TypeName.of(TaskAdded.class)
                                          .value())
                    .build();
            var query = EventStreamQuery.newBuilder()
                    .addFilter(taskAddedType)
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            assertDone(done);

            var assertResultEvents = assertThat(observer.getEvents());
            assertResultEvents.hasSize(2);
            assertResultEvents.containsExactly(taskAdded1, taskAdded2);
        }

        @Test
        @DisplayName("type, whatever the prefix of the type URL")
        void typeWithAnyTypeUrlPrefix() {
            var now = currentTime();

            var packedNow = taskAdded(now);
            var withGoogleApisPrefix = withTypeUrlPrefix(taskAdded(now), "type.googleapis.com");
            var withSpinePrefix = withTypeUrlPrefix(taskAdded(now), "type.spine.io");
            var projectCreated = withTypeUrlPrefix(projectCreated(now), "type.spine.io");

            eventStore.append(packedNow);
            eventStore.append(withGoogleApisPrefix);
            eventStore.append(withSpinePrefix);
            eventStore.append(projectCreated);

            var taskAddedType = EventFilter.newBuilder()
                    .setEventType(TypeName.of(TaskAdded.class)
                                          .value())
                    .build();
            var query = EventStreamQuery.newBuilder()
                    .addFilter(taskAddedType)
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            assertDone(done);

            assertThat(observer.getEvents())
                    .containsExactly(packedNow, withGoogleApisPrefix, withSpinePrefix);
        }

        private Event withTypeUrlPrefix(Event event, String prefix) {
            var message = event.getMessage();
            var typeName = TypeName.ofEnclosed(message);
            var repacked = message.toBuilder()
                    .setTypeUrl(prefix + TYPE_URL_SEPARATOR + typeName.value())
                    .build();
            return event.toBuilder()
                    .setMessage(repacked)
                    .build();
        }

        @Test
        @DisplayName("type and limit")
        void typeAndLimit() {
            var now = currentTime();
            var future = add(now, seconds(1));

            var taskAdded1 = taskAdded(now);
            var projectCreated = projectCreated(now);
            var taskAdded2 = taskAdded(future);

            eventStore.append(taskAdded1);
            eventStore.append(projectCreated);
            eventStore.append(taskAdded2);

            var taskAddedType = EventFilter.newBuilder()
                    .setEventType(TypeName.of(TaskAdded.class)
                                          .value())
                    .build();
            var expectedSize = 1;
            var query = EventStreamQuery.newBuilder()
                    .addFilter(taskAddedType)
                    .setLimit(limitOf(expectedSize))
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            assertDone(done);

            var assertResultEvents = assertThat(observer.getEvents());
            assertResultEvents.hasSize(1);
            assertResultEvents.containsExactly(taskAdded1);
        }

        @Test
        @DisplayName("time bounds and type")
        void timeBoundsAndType() {
            var delta = seconds(111);
            var present = currentTime();
            var past = subtract(present, delta);
            var future = add(present, delta);

            var eventInPast = taskAdded(past);
            var eventInPresent = projectCreated(present);
            var eventInFuture = taskAdded(future);

            eventStore.append(eventInPast);
            eventStore.append(eventInPresent);
            eventStore.append(eventInFuture);

            var taskAddedType = EventFilter.newBuilder()
                    .setEventType(TypeName.of(TaskAdded.class)
                                          .value())
                    .build();
            var query = EventStreamQuery.newBuilder()
                    .setAfter(past)
                    .addFilter(taskAddedType)
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            assertDone(done);

            var assertResultEvents = assertThat(observer.getEvents());
            assertResultEvents.hasSize(1);
            assertResultEvents.containsExactly(eventInFuture);
        }

        @Test
        @DisplayName("time bounds, type and limit")
        void timeBoundsTypeAndFuture() {
            var delta = seconds(111);
            var present = currentTime();
            var past = subtract(present, delta);
            var future = add(present, delta);
            var distantFuture = add(future, delta);

            var eventInPast = taskAdded(past);
            var eventInPresent = projectCreated(present);
            var eventInFuture = taskAdded(future);
            var eventInDistantFuture = taskAdded(distantFuture);

            eventStore.append(eventInPast);
            eventStore.append(eventInPresent);
            eventStore.append(eventInFuture);
            eventStore.append(eventInDistantFuture);

            var taskAddedType = EventFilter.newBuilder()
                    .setEventType(TypeName.of(TaskAdded.class)
                                          .value())
                    .build();
            var query = EventStreamQuery.newBuilder()
                    .setAfter(past)
                    .addFilter(taskAddedType)
                    .setLimit(limitOf(1))
                    .build();
            var done = new AtomicBoolean(false);
            var observer = new ResponseObserver(done);
            eventStore.read(query, observer);
            assertDone(done);

            var assertResultEvents = assertThat(observer.getEvents());
            assertResultEvents.hasSize(1);
            assertResultEvents.containsExactly(eventInFuture);
        }

        private EventStreamQuery.Limit limitOf(int value) {
            return EventStreamQuery.Limit.newBuilder()
                    .setValue(value)
                    .build();
        }
    }

    @Test
    @DisplayName("do nothing when appending empty `Iterable`")
    void processEmptyIterable() {
        eventStore.appendAll(Collections.emptySet());
    }

    @Test
    @DisplayName("fail to store events of different tenants in single operation")
    void rejectEventsFromDifferentTenants() {
        var firstTenantId = TenantId.newBuilder()
                .setValue("abc")
                .buildPartial();
        var secondTenantId = TenantId.newBuilder()
                .setValue("xyz")
                .buildPartial();
        var firstTenantActor = ActorContext.newBuilder()
                .setTenantId(firstTenantId)
                .buildPartial();
        var secondTenantActor = ActorContext.newBuilder()
                .setTenantId(secondTenantId)
                .buildPartial();
        var firstTenantOrigin = Origin.newBuilder()
                .setActorContext(firstTenantActor)
                .buildPartial();
        var secondTenantOrigin = Origin.newBuilder()
                .setActorContext(secondTenantActor)
                .buildPartial();
        var firstTenantContext = EventContext.newBuilder()
                .setPastMessage(firstTenantOrigin)
                .buildPartial();
        var secondTenantContext = EventContext.newBuilder()
                .setPastMessage(secondTenantOrigin)
                .buildPartial();
        var firstTenantEvent = Event.newBuilder()
                .setContext(firstTenantContext)
                .buildPartial();
        var secondTenantEvent = Event.newBuilder()
                .setContext(secondTenantContext)
                .buildPartial();
        Collection<Event> event = ImmutableSet.of(firstTenantEvent, secondTenantEvent);

        assertThrows(IllegalArgumentException.class, () -> eventStore.appendAll(event));
    }

    @SlowTest
    @Test
    @DisplayName("be able to store events in parallel")
    void storeInParallel() {
        var eventCount = 10_000;
        var futures =
                Stream.generate(GivenEvent::arbitrary)
                      .limit(eventCount)
                      .map(event -> runAsync(() -> waitAndStore(event), executor))
                      .toArray(CompletableFuture[]::new);
        var allFutures = allOf(futures);
        allFutures.join();
        MemoizingObserver<Event> observer = memoizingObserver();
        eventStore.read(EventStreamQuery.getDefaultInstance(), observer);
        assertThat(observer.isCompleted())
                .isTrue();
        assertThat(observer.responses())
                .hasSize(eventCount);
    }

    private void waitAndStore(Event event) {
        sleepUninterruptibly(ofMillis(random(20, 40)));
        eventStore.append(event);
    }
}
