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
 * This package provides classes and interfaces for performing client requests like
 * posting commands, running queries, or creating subscriptions.
 *
 * <p>The term <em>actor</em> used in this API means the user on behalf of whom requests
 * are created and executed. The package provides two levels of API.
 *
 * <dl>
 *   <dt><strong>High-level {@link io.spine.client.Client} API</strong></dt>
 *   <dd>is meant for client-side Java applications that would communicate with backend
 *   services via a gRPC connection. An instance of the {@link io.spine.client.Client} class
 *   establishes this connection and serves as a fluent API gateway for composing and posting
 *   requests.
 *   </dd>
 *
 *   <dt><strong>Low-level {@link io.spine.client.ActorRequestFactory} API</strong></dt>
 *   <dd>is meant for server-side code that needs to speak to backend services without involving
 *   gRPC. This API is also used by the High-level API implementation.</dd>
 * </dl>
 *
 * <p>The {@link io.spine.client.Filters} utility class provides methods for composing filtering
 * conditions for both levels of the API.
 *
 * <p>When subscribing, the Client API accepts an implementation of a functional interface
 * (see {@link io.spine.client.StateConsumer} and {@link io.spine.client.EventConsumer}).
 * Errors occurring when streaming or consuming messages are handled via
 * {@link io.spine.client.ErrorHandler} and {@link io.spine.client.ConsumerErrorHandler}
 * correspondingly.
 */
@CheckReturnValue
@NullMarked
package io.spine.client;

import com.google.errorprone.annotations.CheckReturnValue;

import org.jspecify.annotations.NullMarked;
