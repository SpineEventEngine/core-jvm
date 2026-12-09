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

package io.spine.server

/**
 * Marks the builders of the Kotlin DSL that configures a server.
 *
 * Inside a block nested in another block of this DSL, such as `under<Tests> { }` inside
 * `serverEnvironment { }`, the members of the outer builder cannot be called without
 * naming their receiver. So a call meant for the inner builder cannot reach the outer one
 * by mistake.
 *
 * The annotation marks either a builder class, or the type of the receiver of a DSL function.
 * [singleTenantContext] and [multiTenantContext] mark the receiver type rather than
 * the [BoundedContextBuilder] class. So only the blocks of these functions are scoped,
 * and not every other lambda that has a builder as its receiver.
 * Hence the targets include [AnnotationTarget.TYPE].
 *
 * @see application
 * @see serverEnvironment
 * @see singleTenantContext
 * @see multiTenantContext
 */
@DslMarker
@Target(AnnotationTarget.CLASS, AnnotationTarget.TYPE)
public annotation class ServerDsl
