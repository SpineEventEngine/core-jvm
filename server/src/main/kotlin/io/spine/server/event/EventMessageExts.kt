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

package io.spine.server.event

import io.spine.base.EventMessage
import io.spine.server.tuple.EitherOf2

/**
 * Converts this [EventMessage] into [Just].
 */
public fun <E : EventMessage> E.just(): Just<E> = Just(this)

/**
 * Converts this [EventMessage] into [EitherOf2], placing it into the slot of the type `A`.
 */
public fun <E : EventMessage, B : EventMessage> E.asA(): EitherOf2<E, B> = EitherOf2.withA(this)

/**
 * Converts this [EventMessage] into [EitherOf2], placing it into the slot of the type `B`.
 */
public fun <E : EventMessage, A : EventMessage> E.asB(): EitherOf2<A, E> = EitherOf2.withB(this)
