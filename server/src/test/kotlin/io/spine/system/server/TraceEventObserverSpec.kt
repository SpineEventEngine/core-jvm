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

package io.spine.system.server

import io.kotest.matchers.collections.shouldHaveSize
import io.spine.core.Signal
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.ContextSpec
import io.spine.server.given.LogRecorder
import io.spine.server.trace.Tracer
import io.spine.server.trace.TracerFactory
import io.spine.server.trace.given.TracingTestEnv.scheduleFlight
import io.spine.server.trace.given.airport.AirportContext
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.testApplication
import java.util.logging.Level
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`TraceEventObserver` should")
internal class TraceEventObserverSpec {

    @Test
    @MuteLogging
    fun `log the type name of a signal that cannot be traced`() {
        val application = testApplication {
            add(AirportContext.builder().setTracerFactory(FailingTracerFactory()))
        }
        val command = TestActorRequestFactory(javaClass).createCommand(scheduleFlight())

        val messages = LogRecorder(TraceEventObserver::class.java, Level.SEVERE).use { log ->
            application.use {
                it.contexts().single().commandBus().post(command, noOpObserver())
            }
            log.messages
        }

        messages.filter { "`spine.test.trace.ScheduleFlight`" in it } shouldHaveSize 1
    }
}

/**
 * A factory that fails to trace any signal.
 */
private class FailingTracerFactory : TracerFactory {

    private var open = true

    override fun trace(context: ContextSpec, signalMessage: Signal<*, *, *>): Tracer =
        error("Unable to trace the signal.")

    override fun isOpen(): Boolean = open

    override fun close() {
        open = false
    }
}
