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

@file:OptIn(ExperimentalApi::class, ExperimentalOtelTracing::class)

package io.spine.server.trace.otel

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.opentelemetry.kotlin.ExperimentalApi
import io.spine.server.ContextSpec.singleTenant
import io.spine.server.trace.given.TracingTestEnv.scheduleFlight
import io.spine.server.trace.otel.given.RecordingSpanProcessor
import io.spine.server.trace.otel.given.recordingOpenTelemetry
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`OtelTracerFactory` should")
internal class OtelTracerFactorySpec {

    private val requests = TestActorRequestFactory(OtelTracerFactorySpec::class.java)
    private val spec = singleTenant(OtelTracerFactorySpec::class.java.name)
    private lateinit var factory: OtelTracerFactory

    @BeforeEach
    fun setUp() {
        val otel = recordingOpenTelemetry(RecordingSpanProcessor())
        factory = OtelTracerFactory(otel)
    }

    @Test
    fun `create an 'OtelTracer'`() {
        val command = requests.command().create(scheduleFlight())
        val tracer = factory.trace(spec, command)
        tracer.shouldBeInstanceOf<OtelTracer>()
    }

    @Nested
    @DisplayName("track its open state")
    inner class OpenState {

        @Test
        fun `being open right after creation`() {
            factory.isOpen shouldBe true
        }

        @Test
        fun `being closed after 'close()'`() {
            factory.close()
            factory.isOpen shouldBe false
        }
    }
}
