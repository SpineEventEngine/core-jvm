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

package io.spine.server.model

import com.google.errorprone.annotations.Immutable
import com.google.protobuf.Message
import io.spine.server.model.ResultShape.ITERABLE
import io.spine.server.model.ResultShape.OPTIONAL
import io.spine.server.model.ResultShape.SINGLE
import kotlin.reflect.KClass

/**
 * The shape of the result of a receptor: one message, or a container of messages.
 */
public enum class ResultShape {

    /**
     * One message.
     */
    SINGLE,

    /**
     * An `Iterable` of messages, such as a `List` or a tuple.
     */
    ITERABLE,

    /**
     * An `Optional` message.
     */
    OPTIONAL
}

/**
 * The rule for the result of a receptor.
 *
 * A result matches the rule if it has the [shape] of the rule, and its messages are
 * of the [type] of the rule or of its subtypes.
 *
 * @property shape The shape of the result.
 * @property type The type of the messages of the result.
 */
@Immutable
public data class ResultRule(
    public val shape: ResultShape,
    public val type: KClass<out Message>
) {

    /**
     * Creates the rules for the results of each shape.
     */
    internal companion object {

        /**
         * Creates the rule for one message of the type [T].
         */
        inline fun <reified T : Message> single(): ResultRule =
            ResultRule(SINGLE, T::class)

        /**
         * Creates the rule for an `Iterable` of messages of the type [T].
         */
        inline fun <reified T : Message> iterable(): ResultRule =
            ResultRule(ITERABLE, T::class)

        /**
         * Creates the rule for an `Optional` message of the type [T].
         */
        inline fun <reified T : Message> optional(): ResultRule =
            ResultRule(OPTIONAL, T::class)
    }
}
