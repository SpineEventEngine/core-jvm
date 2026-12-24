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

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Timestamp;
import io.spine.core.Event;
import io.spine.grpc.MemoizingObserver;
import io.spine.server.event.EventStore;
import io.spine.server.event.EventStreamQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.grpc.StreamObservers.memoizingObserver;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`EmptyEventStore` should")
class EmptyEventStoreTest {

    @Test
    @DisplayName("do nothing on `append(Event)`")
    void notAppend() {
        EventStore store = new EmptyEventStore();
        store.append(Event.getDefaultInstance());
        assertEmpty(store);
    }

    @Test
    @DisplayName("do nothing on `appendAll(Iterable<Event>)`")
    void notAppendAll() {
        EventStore store = new EmptyEventStore();
        store.appendAll(ImmutableList.of(Event.getDefaultInstance()));
        assertEmpty(store);
    }

    @Test
    @DisplayName("be open and close")
    void beOpen() throws Exception {
        EventStore eventStore = new EmptyEventStore();
        assertTrue(eventStore.isOpen());
        eventStore.close();
        assertFalse(eventStore.isOpen());
    }

    private static void assertEmpty(EventStore store) {
        var query = EventStreamQuery.newBuilder()
                .setAfter(Timestamp.getDefaultInstance())
                .buildPartial();
        MemoizingObserver<Event> observer = memoizingObserver();
        store.read(query, observer);
        assertTrue(observer.isCompleted());
        assertThat(observer.responses()).isEmpty();
    }
}
