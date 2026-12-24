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

package io.spine.server.projection.given.dispatch;

import io.spine.annotation.VisibleForTesting;
import io.spine.base.EventMessage;
import io.spine.base.ProjectionState;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.core.Events;
import io.spine.server.entity.EntityLifecycle;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionEndpoint;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.type.EventEnvelope;
import io.spine.testing.server.NoOpLifecycle;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.protobuf.AnyPacker.pack;

/**
 * A test utility for dispatching events to a {@code Projection} in test purposes.
 */
@VisibleForTesting
public class ProjectionEventDispatcher {

    /** Prevents instantiation from outside. */
    private ProjectionEventDispatcher() {
    }

    /**
     * Dispatches the {@code Event} to the given {@code Projection}.
     */
    public static void dispatch(Projection<?, ?, ?> projection, Event event) {
        checkNotNull(projection);
        checkNotNull(event);
        var envelope = EventEnvelope.of(event);
        TestProjectionEndpoint.dispatch(projection, envelope);
    }

    /**
     * Dispatches the passed {@code Event} message along with its context
     * to the given {@code Projection}.
     */
    public static void dispatch(Projection<?, ?, ?> projection,
                                EventMessage eventMessage,
                                EventContext eventContext) {
        checkNotNull(projection);
        checkNotNull(eventMessage);
        checkNotNull(eventContext);

        var event = Event.newBuilder()
                           .setId(Events.generateId())
                           .setMessage(pack(eventMessage))
                           .setContext(eventContext)
                           .build();
        TestProjectionEndpoint.dispatch(projection, EventEnvelope.of(event));
    }

    private static class TestProjectionEndpoint<I,
                                                P extends Projection<I, S, ?>,
                                                S extends ProjectionState<I>>
            extends ProjectionEndpoint<I, P, S> {

        private TestProjectionEndpoint(EventEnvelope event) {
            super(new TestProjectionRepository<>(), event);
        }

        private static <I, P extends Projection<I, S, ?>, S extends ProjectionState<I>>
        void dispatch(P projection, EventEnvelope event) {
            var endpoint = new TestProjectionEndpoint<I, P, S>(event);
            endpoint.runTransactionFor(projection);
        }
    }

    /**
     * Test-only projection repository that exposes {@code Repository.Lifecycle} class.
     */
    private static class TestProjectionRepository<I,
                                                  P extends Projection<I, S, ?>,
                                                  S extends ProjectionState<I>>
            extends ProjectionRepository<I, P, S> {

        @Override
        public EntityLifecycle lifecycleOf(I id) {
            return NoOpLifecycle.instance();
        }
    }
}
