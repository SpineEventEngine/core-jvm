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

/**
 * This package defines the Spine Trace API.
 *
 * <p>The API allows users to integrate with various tracing systems in order to monitor the message
 * flow in their systems.
 *
 * <p>The API is invoked via system events that occur when a message is processed by an entity.
 *
 * <p>Currently, Trace API does not support monitoring standalone commanders, reactors,
 * and subscribers. It is only applicable to entities, such as
 * {@link io.spine.server.aggregate.Aggregate Aggregates},
 * {@link io.spine.server.procman.ProcessManager ProcessManagers},
 * and {@link io.spine.server.projection.Projection Projections}.
 *
 * <p>The entry point to integrating a third-party tracing system with a Spine-based application is
 * {@link io.spine.server.trace.TracerFactory}. A single {@code TracerFactory} can be used in one or
 * more bounded contexts.
 *
 * @see io.spine.server.trace.TracerFactory
 * @see io.spine.server.trace.Tracer
 * @see io.spine.server.ServerEnvironment#tracing()
 */

@CheckReturnValue
@NullMarked
package io.spine.server.trace;

import com.google.errorprone.annotations.CheckReturnValue;

import org.jspecify.annotations.NullMarked;
