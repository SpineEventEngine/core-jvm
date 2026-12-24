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

package io.spine.server.route

import io.spine.base.Routable
import io.spine.core.SignalContext

/**
 * A route for a message to be delivered to several entities.
 *
 * @param I The type of the entity IDs.
 * @param M The type of messages to get IDs from.
 * @param C The type of message context.
 *
 * @see Unicast
 */
public fun interface Multicast<I : Any, M : Routable, C : SignalContext> : RouteFn<M, C, Set<I>>
