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
 * This package provides test utilities for implementing black box server testing.
 * Such tests would provide an ability to test complex systems without setting up
 * the infrastructure.
 *
 * <p>One such black box example is for {@link io.spine.testing.server.blackbox.BlackBox
 * Bounded Context testing}. It allows sending Commands and Events to the
 * {@link io.spine.server.BoundedContext Bounded Context} and then verifying their effect
 * inside the Bounded Context.
 *
 * <p>Another one is for {@link io.spine.testing.server.blackbox.AppBlackBox testing Application
 * Queries}, which read the data of several Bounded Contexts. It runs an Application Query
 * in an {@link io.spine.server.Application Application}, and allows verifying what the reader
 * gets.
 *
 * @see io.spine.testing.server.blackbox.BlackBox
 * @see io.spine.testing.server.blackbox.AppBlackBox
 */
@CheckReturnValue
@NullMarked
package io.spine.testing.server.blackbox;

import com.google.errorprone.annotations.CheckReturnValue;

import org.jspecify.annotations.NullMarked;
