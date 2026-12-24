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

import io.spine.dependency.lib.OpenTelemetryKotlin

plugins {
    module
    id("io.spine.core-jvm")
}

dependencies {
    api(project(":server"))

    // The Kotlin OpenTelemetry API. Exposed in the public API of
    // `OtelTracerFactory`, hence `api` rather than `implementation`.
    api(OpenTelemetryKotlin.api)

    // The Kotlin OpenTelemetry SDK is required only by tests, which configure
    // an `OpenTelemetry` instance with a recording span processor. `core`
    // exposes the SDK API; `implementation` adds the `createOpenTelemetry { }`
    // entry point.
    testImplementation(OpenTelemetryKotlin.core)
    testImplementation(OpenTelemetryKotlin.implementation)

    // Reuse the message-tracing test fixtures (the `Airport` sample context)
    // declared by the `server` module.
    testImplementation(testFixtures(project(":server")))
    testImplementation(project(":server-testlib"))
}
