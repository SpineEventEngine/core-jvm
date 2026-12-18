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

import io.grpc.stub.StreamObserver;
import io.spine.annotation.Internal;
import io.spine.core.Event;
import io.spine.server.event.EventStore;
import io.spine.server.event.EventStreamQuery;

/**
 * An implementation of {@link EventStore} that never stores any events.
 */
@Internal
public final class EmptyEventStore implements EventStore {

    private boolean open = true;

    @Override
    public void append(Event event) {
        // NOP.
    }

    @Override
    public void appendAll(Iterable<Event> events) {
        // NOP.
    }

    @Override
    public void read(EventStreamQuery request, StreamObserver<Event> responseObserver) {
        responseObserver.onCompleted();
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() {
        open = false;
    }
}
