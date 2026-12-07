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

package io.spine.server.stand

import com.google.protobuf.Message
import io.spine.client.AppQuery
import io.spine.client.EntityStateWithVersion
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.core.BoundedContextName
import io.spine.protobuf.AnyPacker
import io.spine.validation.NonValidated
import com.google.protobuf.Any as AnyProto

/**
 * The [read-side filters][ReadSideFilter] that the messages of a read pass on their way
 * to the reader.
 *
 * The filters are kept in stages. A stage has the filters added to one place: a Bounded
 * Context, or an application. A message passes the stages one after another, so
 * the filters of a context run before the filters of the application.
 *
 * In a stage, a message that the read returns goes to the filters of its type, in the order
 * of adding. If one of the filters handles held messages, the messages that the returned one
 * holds are then filtered too, depth-first: the fields in the order of their numbers,
 * the items of a repeated field in the order of their indexes, and the values of a map in
 * the order of their keys. A held message goes only to the filters that handle held messages.
 *
 * A message that the reader gets beside the returned one, such as the context of an event,
 * is filtered as a held message.
 *
 * The class is `internal`, and its members are public for the Java code of the framework.
 */
internal class ReadSideFilters private constructor(private val stages: List<FilterStage>) {

    /**
     * Tells if there are no filters, so that a message passes unchanged.
     */
    val isEmpty: Boolean
        get() = stages.isEmpty()

    /**
     * Obtains the same filters for the messages that the given Bounded Context supplies.
     */
    fun producedBy(context: BoundedContextName): ReadSideFilters =
        if (isEmpty) this else ReadSideFilters(stages.map { it.producedBy(context) })

    /**
     * Obtains the filters that apply these filters first, and then the given ones.
     */
    fun then(next: ReadSideFilters): ReadSideFilters = when {
        next.isEmpty -> this
        isEmpty -> next
        else -> ReadSideFilters(stages + next.stages)
    }

    /**
     * Applies the filters to the given message that the given read returns.
     *
     * @return The message for the reader, or `null` if a filter removed the message.
     * @throws IllegalStateException If a filter throws.
     */
    fun applyTo(message: Message, operation: ReadSideOperation): @NonValidated Message? =
        stages.fold<FilterStage, Message?>(message) { current, stage ->
            current?.let { stage.applyTo(it, operation) }
        }

    /**
     * Applies the filters to the message that the given read returns packed as `Any`.
     *
     * The message is unpacked only if there are filters for its type, or for the messages
     * that a returned one may hold.
     *
     * @return The given `Any` if the filters changed nothing, the `Any` with the changed
     *   message, or `null` if a filter removed the message.
     * @throws IllegalStateException If a filter throws.
     */
    fun applyToPacked(packed: AnyProto, operation: ReadSideOperation): AnyProto? {
        val typeName = packed.typeUrl.substringAfterLast(TYPE_URL_SEPARATOR)
        if (stages.none { it.concerns(typeName) }) {
            return packed
        }
        val message = AnyPacker.unpack(packed)
        val result = applyTo(message, operation)
        return when {
            result == null -> null
            result === message -> packed
            else -> packed.withPayload(result)
        }
    }

    /**
     * Applies the filters that handle held messages to the given message, which the reader
     * gets beside the returned one: the given parent holds it in the given field.
     *
     * This is how the context of an event is filtered. A subscription returns the message
     * of the event, and the event holds the context beside the message.
     *
     * @return The given message if the filters changed nothing, its changed copy, or `null`
     *   if a filter removed the message.
     * @throws IllegalStateException If a filter throws.
     */
    fun <M : Message> applyToHeld(
        message: M,
        parent: Message,
        field: ReadSideField,
        operation: ReadSideOperation
    ): @NonValidated M? {
        val result = stages.fold<FilterStage, Message?>(message) { current, stage ->
            current?.let { stage.applyToHeld(it, parent, field, operation) }
        }
        @Suppress("UNCHECKED_CAST") // A filter returns a message of the type that it got.
        return result as M?
    }

    /**
     * Applies the filters to the entity states of the given response to the given query.
     *
     * @param response The response to filter.
     * @param query The query that the response answers.
     * @param enclosing The Application Query whose handler runs the [query], or `null` if
     *   the query does not come from such a handler.
     * @return The given response if the filters changed nothing, or its copy without
     *   the removed states and with the changed ones.
     * @throws IllegalStateException If a filter throws.
     */
    fun applyToStates(
        response: QueryResponse,
        query: Query,
        enclosing: AppQuery? = null
    ): @NonValidated QueryResponse {
        if (isEmpty) {
            return response
        }
        val operation = ReadSideOperation.QueryExecution(query, enclosing)
        val states = response.messageList
        val kept = states.mapNotNull { filtered(it, operation) }
        return if (kept.sameAs(states)) {
            response
        } else {
            response.toBuilder()
                .clearMessage()
                .addAllMessage(kept)
                .buildPartial()
        }
    }

    /**
     * Applies the filters to the given entity state.
     *
     * @return The given state if the filters changed nothing, its copy with the changed
     *   state, or `null` if a filter removed the state.
     */
    private fun filtered(
        state: EntityStateWithVersion,
        operation: ReadSideOperation
    ): @NonValidated EntityStateWithVersion? {
        val packed = state.state
        val result = applyToPacked(packed, operation)
        return when {
            result == null -> null
            result === packed -> state
            else -> state.toBuilder()
                .setState(result)
                .buildPartial()
        }
    }

    companion object {

        /**
         * The character after which a type URL has the full name of the Protobuf type.
         */
        private const val TYPE_URL_SEPARATOR = '/'

        private val empty = ReadSideFilters(emptyList())

        /**
         * Obtains the instance with no filters.
         */
        @JvmStatic
        fun none(): ReadSideFilters = empty

        /**
         * Creates the instance with one stage of the given filters, which follow the order
         * of adding.
         */
        @JvmStatic
        fun of(filters: List<ReadSideFilter<*>>): ReadSideFilters =
            if (filters.isEmpty()) empty else ReadSideFilters(listOf(FilterStage.of(filters)))
    }
}

/**
 * Tells if this list has the same items as the given one, in the same order.
 *
 * The items are compared by identity: a filter that changes nothing returns the message
 * it got.
 */
internal fun <T> List<T>.sameAs(other: List<T>): Boolean =
    size == other.size && indices.all { this[it] === other[it] }

/**
 * Obtains the copy of this `Any` that packs the given message, which must have the type
 * of the message packed now.
 */
internal fun AnyProto.withPayload(message: Message): AnyProto =
    toBuilder()
        .setValue(message.toByteString())
        .build()
