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

@file:OptIn(ExperimentalApi::class)

package io.spine.server.trace.otel

import io.opentelemetry.kotlin.ExperimentalApi
import io.opentelemetry.kotlin.OpenTelemetry
import io.opentelemetry.kotlin.tracing.Tracer as OpenTelemetryTracer
import io.spine.annotation.Experimental
import io.spine.core.BoundedContextName
import io.spine.core.MessageId
import io.spine.core.Signal
import io.spine.server.trace.AbstractTracer
import io.spine.system.server.EntityTypeName

/**
 * A [Tracer][io.spine.server.trace.Tracer] that records the handling of a signal
 * as OpenTelemetry spans.
 *
 * Each invocation of [processedBy] starts and immediately ends a span describing
 * a single handling of the [signal][signal] by an entity. The span carries the
 * signal's [timestamp][Signal.timestamp] as its start time and the current time
 * as its end time.
 *
 * Instances are created by [OtelTracerFactory] and are not meant to be reused
 * across signals.
 */
@ExperimentalOtelTracing
@Experimental
public class OtelTracer internal constructor(
    signal: Signal<*, *, *>,
    private val openTelemetry: OpenTelemetry,
    private val tracer: OpenTelemetryTracer,
    private val contextName: BoundedContextName,
) : AbstractTracer(signal) {

    override fun processedBy(receiver: MessageId, receiverType: EntityTypeName) {
        val signalSpan = SignalSpan(contextName, signal(), receiver, receiverType)
        signalSpan.recordWith(openTelemetry, tracer)
    }

    override fun close() {
        // Each span is started and ended within `processedBy`, so there is
        // nothing to flush here. Exporting the recorded spans is the
        // responsibility of the `OpenTelemetry` instance configured by the caller.
    }
}
