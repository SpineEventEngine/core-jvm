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
import io.spine.server.event.Just.Companion.noReaction
import io.spine.server.tuple.Single
import java.io.Serial

/**
 * A tuple of one event.
 *
 * Used when returning an `Iterable` with a single element from a receptor method,
 * for better readability over `Iterable<E>` or `List<E>`.
 *
 * @param E The type of the event.
 */
public class Just<E : EventMessage>(event: E) : Single<E>(event) {

    public companion object {

        @Serial
        private const val serialVersionUID: Long = 0L

        /**
         * The instance of `Just<NoReaction>`.
         */
        public val noReaction: Just<NoReaction> by lazy {
            Just(NoReaction.getDefaultInstance())
        }

        /**
         * A factory method for Java.
         *
         * Prefer the primary constructor in Kotlin.
         *
         * This method is intended to be imported statically.
         */
        @JvmStatic
        public fun <E : EventMessage> just(event: E): Just<E> = Just(event)

        /**
         * Obtains the instance of `Just<NoReaction>` for Java code.
         *
         * Prefer the [noReaction] property of the companion object in Kotlin.
         */
        @JvmStatic
        public fun noReaction(): Just<NoReaction> = noReaction
    }
}
