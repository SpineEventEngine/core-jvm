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

package io.spine.server.trace.otel

/**
 * Marks the OpenTelemetry-based Spine tracing API as experimental.
 *
 * The API is built on the alpha Kotlin OpenTelemetry API
 * (`io.opentelemetry.kotlin`) and may change in a backward-incompatible way, or be
 * removed, in a future release. Opt in explicitly — either by annotating the using
 * declaration with this marker, or with `@OptIn(ExperimentalOtelTracing::class)` —
 * to acknowledge the instability.
 */
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "The Spine OpenTelemetry tracing API is experimental and may change."
)
@MustBeDocumented
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
)
public annotation class ExperimentalOtelTracing
