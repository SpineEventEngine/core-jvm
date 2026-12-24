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
 * This package contains tests of high-level {@link io.spine.client.Client} API. For the tests of
 * low-level client API based on {@link io.spine.client.ActorRequestFactory} please see the same
 * package in the {@link ":client"} module.
 *
 * <p>High-level Client API tests are placed under the {@code ":server"} module because they
 * are based on client-server communications that in turn require backend classes
 * like {@link io.spine.server.Server} or {@link io.spine.server.BoundedContextBuilder}.
 * The {@code ":server"} module itself also depends on {@code ":client"}. Placing these client
 * tests here avoids dependency from {@code "testImplementation"} of {@code ":client"}
 * to {@code ":server"}, which is not circular but in some cases is not handled by Gradle.
 */
@CheckReturnValue
@NullMarked
package io.spine.client;

import com.google.errorprone.annotations.CheckReturnValue;

import org.jspecify.annotations.NullMarked;
