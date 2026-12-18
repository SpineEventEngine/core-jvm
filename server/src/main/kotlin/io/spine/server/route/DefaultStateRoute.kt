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
import com.google.protobuf.Message
import io.spine.base.EntityState
import io.spine.base.Field
import io.spine.core.EventContext
import io.spine.protobuf.defaultInstance
import io.spine.type.sourceName
import io.spine.util.Exceptions.newIllegalStateException
import java.util.concurrent.ConcurrentHashMap

/**
 * Obtains the route as a value of the first field matching the type of
 * the identifiers of the entities to which a state update is delivered.
 *
 * Descriptors of discovered fields are cached.
 *
 * If a passed message does not have a field of the required ID type,
 * `IllegalStateException` will be thrown.
 *
 * @param I The type of the entities to which deliver the updates.
 */
internal class DefaultStateRoute<I : Any>
private constructor(private val idClass: Class<I>) : StateUpdateRoute<I, EntityState<*>> {

    /**
     * Descriptors of fields matching the ID class by message type.
     */
    private val fields: MutableMap<Class<out Message>, FieldDescriptor> = ConcurrentHashMap()

    fun supports(stateType: Class<out EntityState<*>>): Boolean {
        val type = stateType.defaultInstance.descriptorForType
        val idField = Field.findIdField(idClass, type)
        return idField.isPresent
    }

    /**
     * Obtains the ID from the first field of the passed message that matches the type
     * of identifiers used by this route.
     *
     * If such a field is discovered, its descriptor is remembered and associated
     * with the class of the state so that subsequent calls are faster.
     *
     * If a field matching the ID type is not found, the method
     * throws `IllegalStateException`.
     *
     * @param message The entity state message.
     * @param context The context of the update event, not used, in this default route.
     * @return a one-element set with the ID.
     * @throws IllegalStateException if the passed state instance does not have
     *   a field of the required ID type.
     */
    override fun invoke(message: EntityState<*>, context: EventContext): Set<I> {
        val messageClass: Class<out EntityState<*>> = message.javaClass
        val field = fields[messageClass]
        if (field != null) {
            return fieldToSet(field, message)
        }

        val fd = Field.findIdField(idClass, message.descriptorForType)
            .orElseThrow {
                newIllegalStateException(
                    "Unable to find a field matching the type `%s`" +
                            " in the message of the type `%s`.",
                    idClass.sourceName(), messageClass.sourceName()
                )
            }
        fields[messageClass] = fd
        val result = fieldToSet(fd, message)
        return result
    }

    private fun fieldToSet(field: FieldDescriptor, state: EntityState<*>): Set<I> {
        val fieldValue = state.getField(field)
        val id = idClass.cast(fieldValue)
        return EventRoute.withId(id)
    }

    companion object {

        /**
         * Creates a new instance.
         *
         * @param idClass The class of identifiers used for the routing.
         */
        fun <I : Any> newInstance(idClass: Class<I>): DefaultStateRoute<I> =
            DefaultStateRoute(idClass)
    }
}
