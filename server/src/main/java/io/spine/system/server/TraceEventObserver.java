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

package io.spine.system.server;

import io.spine.annotation.Internal;
import io.spine.core.Subscribe;
import io.spine.server.ContextSpec;
import io.spine.server.event.AbstractSubscriber;
import io.spine.server.trace.TracerFactory;
import io.spine.system.server.event.CommandDispatchedToHandler;
import io.spine.system.server.event.EventDispatchedToReactor;
import io.spine.system.server.event.EventDispatchedToSubscriber;
import io.spine.system.server.event.EventImported;
import io.spine.system.server.event.SignalDispatchedMixin;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.lang.String.format;

/**
 * An event subscriber that listens to {@linkplain SignalDispatchedMixin dispatching events}.
 */
@Internal
public final class TraceEventObserver extends AbstractSubscriber {

    private final ContextSpec context;
    private final TracerFactory tracing;

    public TraceEventObserver(ContextSpec context, TracerFactory tracing) {
        super();
        this.context = checkNotNull(context);
        this.tracing = checkNotNull(tracing);
    }

    @Subscribe
    void on(EventDispatchedToSubscriber event) {
        trace(event);
    }

    @Subscribe
    void on(EventDispatchedToReactor event) {
        trace(event);
    }

    @Subscribe
    void on(EventImported event) {
        trace(event);
    }

    @Subscribe
    void on(CommandDispatchedToHandler event) {
        trace(event);
    }

    private void trace(SignalDispatchedMixin<?> event) {
        var payload = event.getPayload();
        try (var tracer = tracing.trace(context, payload)) {
            tracer.processedBy(event.getReceiver(), event.getEntityType());
        } catch (Exception e) {
            logger().atError().withCause(e).log(() -> format(
                    "Error during trace construction on the event with type `%s`.",
                    payload.enclosedTypeUrl()));
        }
    }
}
