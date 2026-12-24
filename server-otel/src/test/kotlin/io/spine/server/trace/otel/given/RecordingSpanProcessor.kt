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

package io.spine.server.trace.otel.given

import io.opentelemetry.kotlin.ExperimentalApi
import io.opentelemetry.kotlin.context.Context
import io.opentelemetry.kotlin.export.OperationResultCode
import io.opentelemetry.kotlin.tracing.data.SpanData
import io.opentelemetry.kotlin.tracing.export.SpanProcessor
import io.opentelemetry.kotlin.tracing.model.ReadWriteSpan
import io.opentelemetry.kotlin.tracing.model.ReadableSpan
import java.util.Collections.synchronizedList

/**
 * A [SpanProcessor] that records every ended span in memory, for assertions in tests.
 */
class RecordingSpanProcessor : SpanProcessor {

    private val recorded: MutableList<SpanData> = synchronizedList(mutableListOf())

    /**
     * An immutable snapshot of the spans recorded so far.
     */
    val spans: List<SpanData>
        get() = synchronized(recorded) { recorded.toList() }

    override fun onStart(span: ReadWriteSpan, parentContext: Context): Unit = Unit

    override fun onEnding(span: ReadWriteSpan): Unit = Unit

    override fun onEnd(span: ReadableSpan) {
        recorded.add(span.toSpanData())
    }

    override fun isStartRequired(): Boolean = false

    override fun isEndRequired(): Boolean = true

    override suspend fun forceFlush(): OperationResultCode = OperationResultCode.Success

    override suspend fun shutdown(): OperationResultCode = OperationResultCode.Success
}
