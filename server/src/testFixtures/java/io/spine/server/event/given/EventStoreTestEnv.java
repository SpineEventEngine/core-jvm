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

package io.spine.server.event.given;

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Timestamp;
import io.grpc.stub.StreamObserver;
import io.spine.core.Event;
import io.spine.test.event.ProjectCreated;
import io.spine.test.event.TaskAdded;
import io.spine.testdata.Sample;
import io.spine.testing.server.TestEventFactory;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.google.common.collect.Sets.newConcurrentHashSet;
import static org.junit.jupiter.api.Assertions.fail;

public class EventStoreTestEnv {

    private static final TestEventFactory eventFactory =
            TestEventFactory.newInstance(EventStoreTestEnv.class);

    /** Prevents instantiation of this utility class. */
    private EventStoreTestEnv() {
    }

    public static Event projectCreated(Timestamp when) {
        var msg = Sample.messageOfType(ProjectCreated.class);
        return eventFactory.createEvent(msg, null, when);
    }

    public static Event taskAdded(Timestamp when) {
        var msg = Sample.messageOfType(TaskAdded.class);
        return eventFactory.createEvent(msg, null, when);
    }

    public static void assertDone(AtomicBoolean done) {
        if (!done.get()) {
            fail("Please use the `MoreExecutors.directExecutor` in `EventStore` for tests.");
        }
    }

    public static class ResponseObserver implements StreamObserver<Event> {

        private final Collection<Event> events = newConcurrentHashSet();
        private final AtomicBoolean doneFlag;

        public ResponseObserver(AtomicBoolean doneFlag) {
            this.doneFlag = doneFlag;
        }

        public ImmutableSet<Event> getEvents() {
            return ImmutableSet.copyOf(events);
        }

        @Override
        public void onNext(Event value) {
            events.add(value);
        }

        @Override
        public void onError(Throwable t) {
            fail(t.getMessage());
        }

        @Override
        public void onCompleted() {
            doneFlag.getAndSet(true);
        }
    }
}
