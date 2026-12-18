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

import com.google.protobuf.Descriptors.FieldDescriptor
import io.spine.base.Routable
import io.spine.core.SignalContext
import io.spine.type.sourceName
import io.spine.util.Exceptions.newIllegalStateException

/**
 * Routes messages to a single target, whose ID is the same as the first field of
 * the routed message.
 *
 * It is expected that the types of the first field and the identifier are the same.
 *
 * @param I The type of the identifiers.
 * @param M The common supertype for routable messages.
 * @param C The type of the message contexts.
 */
internal class ByFirstField<I : Any, M : Routable, C : SignalContext>(
    private val idClass: Class<I>
) : Unicast<I, M, C> {

    override fun invoke(message: M, context: C): I {
        val field = fieldIn(message)
        val result = getValue(field, message)
        return result
    }

    /**
     * Obtains a descriptor of the first field of the passed message.
     *
     * @throws IllegalStateException if the passed message does not declare fields, or
     *   the field is a repeated field or a map.
     */
    @Suppress("ThrowsCount")
    private fun fieldIn(message: M): FieldDescriptor {
        val type = message.descriptorForType
        val fields = type.fields
        if (fields.isEmpty()) {
            error(
                "Cannot use the type `%s` for routing: it does not declare any field.",
                type.fullName
            )
        }
        val field = fields[0]
        if (field.isMapField) {
            error(
                "The field `%s` is a map and cannot be used for routing.",
                field.fullName
            )
        }
        if (field.isRepeated) {
            error(
                "The field `%s` is repeated and cannot be used for routing.",
                field.fullName
            )
        }
        return field
    }

    private fun error(messageFormat: String, firstArg: String): IllegalStateException {
        throw newIllegalStateException(
            "$messageFormat Please declare a field with the type `%s`.",
            firstArg,
            idClass.sourceName()
        )
    }

    /**
     * Obtains the value of first field making sure the value is of the expected type.
     */
    private fun getValue(field: FieldDescriptor, message: M): I {
        val value = message.getField(field)
        val valueClass: Class<*> = value.javaClass
        if (!idClass.isAssignableFrom(valueClass)) {
            throw newIllegalStateException(
                "The field `%s` has the type `%s` which is not assignable" +
                        " from the expected ID type `%s`.",
                field.fullName,
                valueClass.sourceName(),
                idClass.sourceName()
            )
        }
        val result = idClass.cast(value)
        return result
    }
}
