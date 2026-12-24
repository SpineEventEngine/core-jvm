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
import io.opentelemetry.kotlin.context.Context
import io.opentelemetry.kotlin.tracing.Tracer as OpenTelemetryTracer
import io.spine.base.Time
import io.spine.code.java.ClassName
import io.spine.core.BoundedContextName
import io.spine.core.MessageId
import io.spine.core.Signal
import io.spine.core.SignalId
import io.spine.protobuf.AnyPacker.unpack
import io.spine.system.server.EntityTypeName
import io.spine.time.toNanos

/**
 * A single handling of a [signal] by an entity, recorded as an OpenTelemetry span.
 *
 * A signal may be handled once or many times by different entities. Each handling
 * is recorded as its own span — deliberately, not as a span event on a shared span:
 * OpenTelemetry deprecated the Span Events API in March 2026 in favor of log-based
 * events, so per-handling data is carried by dedicated spans and their attributes.
 * Spans produced for signals that descend from a common root signal share a single
 * [trace][traceIdOf], so that a whole causal chain appears as one trace.
 *
 * @see <a href="https://opentelemetry.io/blog/2026/deprecating-span-events/">Span Events</a>
 */
internal class SignalSpan(
    val contextName: BoundedContextName,
    val signal: Signal<*, *, *>,
    val receiver: MessageId,
    val receiverType: EntityTypeName,
) {

    /**
     * Records this signal handling as a span produced by the given [tracer].
     *
     * The span covers the interval from the signal's [timestamp][Signal.timestamp]
     * to the current time, since the handling has already completed by the time
     * this method is called. Exporting the span is the responsibility of the
     * span processor configured in [otel].
     */
    fun recordWith(otel: OpenTelemetry, tracer: OpenTelemetryTracer) {
        val span = tracer.startSpan(
            name = displayName(),
            parentContext = parentContext(otel),
            startTimestamp = signal.timestamp().toNanos(),
        ) {
            SpanAttribute.entries.forEach { attribute ->
                setStringAttribute(attribute.key, attribute.truncatedValueIn(this@SignalSpan))
            }
        }
        span.end(Time.currentTime().toNanos())
    }

    /**
     * Builds the span display name in the form `"<Receiver> handles <Signal>"`.
     */
    private fun displayName(): String {
        val receiverName = ClassName.of(receiverType.javaClassName).toSimple()
        val signalName = signal.enclosedTypeName().simpleName()
        return "$receiverName handles $signalName".truncated(DISPLAY_NAME_MAX_LENGTH)
    }

    /**
     * Builds the parent context that carries the deterministic trace ID of the
     * causal chain this signal belongs to.
     */
    private fun parentContext(otel: OpenTelemetry): Context {
        val rootId = rootSignalId()
        val parent = otel.spanContext.create(
            traceId = traceIdOf(rootId),
            spanId = spanIdOf(rootId),
            traceFlags = otel.traceFlags.fromHex(SAMPLED_TRACE_FLAGS),
            traceState = otel.traceState.default,
            isRemote = false,
        )
        return otel.context.root().storeSpan(otel.span.fromSpanContext(parent))
    }

    /**
     * Obtains the ID of the root signal of the causal chain this signal belongs to.
     *
     * The ID of a root message always wraps a [SignalId], so the cast is safe. It is
     * unpacked as a concrete message (e.g. a `CommandId` or `EventId`), since
     * [SignalId] is an interface and cannot be instantiated directly.
     */
    private fun rootSignalId(): SignalId =
        unpack(signal.rootMessage().id) as SignalId

    private companion object {

        /**
         * The maximum length of a span display name, in characters.
         */
        const val DISPLAY_NAME_MAX_LENGTH = 128

        /**
         * The hex representation of the "sampled" trace flags.
         *
         * The synthetic parent span context is always marked as sampled so that a
         * parent-based sampler records and exports the emitted handler spans.
         * This matches the always-export behavior of the retired Stackdriver tracer;
         * a caller may still apply its own sampling via the configured `OpenTelemetry` SDK.
         */
        const val SAMPLED_TRACE_FLAGS = "01"
    }
}
