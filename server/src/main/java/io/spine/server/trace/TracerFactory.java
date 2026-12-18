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

package io.spine.server.trace;

import io.spine.annotation.SPI;
import io.spine.core.Signal;
import io.spine.server.Closeable;
import io.spine.server.ContextSpec;

/**
 * A factory of {@link Tracer}s of signal messages.
 *
 * <p>Each tracer is created for a single signal and should not be reused.
 *
 * <p>Implementations may choose to perform I/O operations (i.e. send traces via network) on
 * {@code close()}. It is expected in general that each call to {@link #trace} results in some
 * tracing data produced, however, implementations may ignore some signals.
 */
@SPI
public interface TracerFactory extends Closeable {

    /**
     * Creates a new instance of {@link Tracer} for the given signal.
     *
     * <p>The tracer will be closed externally once it is no longer needed.
     *
     * @param context
     *         specification of the Bounded Context for the signal of which the tracer is created
     * @param signalMessage
     *         the message to trace
     * @return new {@code Tracer}
     */
    Tracer trace(ContextSpec context, Signal<?, ?, ?> signalMessage);
}
