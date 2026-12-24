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

package io.spine.server.trace.given;

import com.google.protobuf.Message;
import io.spine.core.Signal;
import io.spine.server.ContextSpec;
import io.spine.server.trace.Tracer;
import io.spine.server.trace.TracerFactory;

import java.util.Map;

import static com.google.common.collect.Maps.newHashMap;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * An implementation of {@link TracerFactory} that stores the tracing data in memory.
 */
public final class MemoizingTracerFactory implements TracerFactory {

    private final Map<Class<? extends Message>, MemoizingTracer> tracers = newHashMap();
    private boolean closed = false;

    @Override
    public Tracer trace(ContextSpec context, Signal<?, ?, ?> signalMessage) {
        Class<? extends Message> messageType = signalMessage.enclosedMessage()
                                                            .getClass();
        var tracer = tracers.computeIfAbsent(messageType,
                                             cls -> new MemoizingTracer(signalMessage));
        return tracer;
    }

    @Override
    public boolean isOpen() {
        return !closed;
    }

    @Override
    public void close() {
        closed = true;
        tracers.clear();
    }

    public boolean closed() {
        return closed;
    }

    public MemoizingTracer tracer(@SuppressWarnings("unused") ContextSpec unused,
                                  Class<? extends Message> messageType) {
        var tracer = tracers.get(messageType);
        assertNotNull(tracer);
        return tracer;
    }
}
