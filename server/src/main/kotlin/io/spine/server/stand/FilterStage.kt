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

import com.google.protobuf.Descriptors.FieldDescriptor
import com.google.protobuf.Descriptors.FieldDescriptor.JavaType.MESSAGE
import com.google.protobuf.MapEntry
import com.google.protobuf.Message
import io.spine.core.BoundedContextName
import io.spine.core.EventContext
import io.spine.protobuf.AnyPacker
import io.spine.type.TypeName
import io.spine.type.sourceName
import io.spine.validation.NonValidated
import com.google.protobuf.Any as AnyProto

/**
 * The read-side filters added to one place: to a Bounded Context, or to an application.
 *
 * @param filters The filters by the names of the Protobuf types of their messages,
 *   in the order of adding.
 * @param producingContext The name of the Bounded Context that supplies the filtered
 *   messages, or `null` if it is not known.
 */
internal class FilterStage private constructor(
    private val filters: Map<String, List<ReadSideFilter<*>>>,
    private val producingContext: BoundedContextName?
) {

    /**
     * Tells if one of the filters handles the messages that other messages hold.
     */
    private val hasNested: Boolean = filters.values.any { ofType -> ofType.any { it.nested } }

    /**
     * Obtains the stage with the same filters for the messages that the given Bounded
     * Context supplies.
     */
    fun producedBy(context: BoundedContextName): FilterStage = FilterStage(filters, context)

    /**
     * Tells if the stage has filters for a returned message of the given type: the filters
     * of the type itself, or the filters for the messages that a returned one may hold.
     *
     * @param typeName The full name of the Protobuf type of the message.
     */
    fun concerns(typeName: String): Boolean = hasNested || typeName in filters

    /**
     * Applies the filters to the given message that the given read returns.
     *
     * @param message The message to filter.
     * @param operation The read that returns the message.
     * @param eventContext The context of the event if the message is the message of an event,
     *   `null` otherwise.
     * @return The message for the reader, or `null` if a filter removed the message.
     */
    fun applyTo(
        message: Message,
        operation: ReadSideOperation,
        eventContext: EventContext?
    ): @NonValidated Message? =
        FilterPass(
            filters = filters,
            hasNested = hasNested,
            producingContext = producingContext,
            operation = operation,
            eventContext = eventContext
        ).returned(message)

    companion object {

        /**
         * Creates the stage of the given filters, which follow the order of adding.
         */
        fun of(filters: List<ReadSideFilter<*>>): FilterStage {
            val byType = filters.groupBy { TypeName.of(it.messageClass).value() }
            return FilterStage(byType, producingContext = null)
        }
    }
}

/**
 * Applies the filters of one [FilterStage] to one message that a read returns, and to
 * the messages that it holds.
 *
 * @param filters The filters by the names of the Protobuf types of their messages.
 * @param hasNested Tells if one of the filters handles the messages that other messages hold.
 * @param producingContext The name of the Bounded Context that supplies the message,
 *   or `null` if it is not known.
 * @param operation The read that returns the message.
 * @param eventContext The context of the event if the message is the message of an event,
 *   `null` otherwise.
 */
private class FilterPass(
    private val filters: Map<String, List<ReadSideFilter<*>>>,
    private val hasNested: Boolean,
    private val producingContext: BoundedContextName?,
    private val operation: ReadSideOperation,
    private val eventContext: EventContext?
) {

    /**
     * Filters the message that the read returns: runs the filters of its type, and then,
     * if there are filters for held messages, goes through the messages that it holds.
     */
    fun returned(message: Message): @NonValidated Message? {
        val kept = runFilters(message, parent = null, field = null)
        return if (kept != null && hasNested) withHeldFiltered(kept) else kept
    }

    /**
     * Filters the message that the given parent holds in the given field: runs the filters
     * of its type that handle held messages, and then goes through the messages that
     * it holds.
     *
     * A message packed as `Any` is filtered in place of the `Any`.
     */
    private fun held(
        message: Message,
        parent: Message,
        field: ReadSideField
    ): @NonValidated Message? {
        if (message is AnyProto) {
            return packed(message, parent, field)
        }
        return runFilters(message, parent, field)?.let { withHeldFiltered(it) }
    }

    /**
     * Filters the message packed into the given `Any`, and packs the result back if
     * the filters changed it.
     *
     * An `Any` with no type URL holds nothing to filter.
     *
     * @throws io.spine.type.UnknownTypeException If the type of the packed message is
     *   not known.
     */
    private fun packed(any: AnyProto, parent: Message, field: ReadSideField): AnyProto? {
        if (any.typeUrl.isEmpty()) {
            return any
        }
        val payload = AnyPacker.unpack(any)
        val kept = held(payload, parent, field)
        return when {
            kept == null -> null
            kept === payload -> any
            else -> any.withPayload(kept)
        }
    }

    /**
     * Runs the filters of the type of the given message, each on the message that
     * the previous one returned, until one of them removes the message.
     *
     * A message that has a parent goes only to the filters that handle held messages.
     */
    private fun runFilters(
        message: Message,
        parent: Message?,
        field: ReadSideField?
    ): Message? {
        val ofType = filters[message.descriptorForType.fullName].orEmpty()
        val eligible = if (parent == null) ofType else ofType.filter { it.nested }
        if (eligible.isEmpty()) {
            return message
        }
        val context = FilterContext(
            operation = operation,
            producingContext = producingContext,
            eventContext = eventContext,
            parent = parent,
            field = field
        )
        return eligible.fold<ReadSideFilter<*>, Message?>(message) { current, filter ->
            current?.let { call(filter, it, context) }
        }
    }

    /**
     * Calls the filter with the given message.
     *
     * Any exception of the filter is reported as its failure, with the name of the filter.
     * This includes a `CancellationException`: a filter is not a suspending function, so
     * such an exception comes from the code of the filter and does not cancel the read.
     * If the filter was interrupted, the thread stays interrupted.
     *
     * @throws IllegalStateException If the filter throws.
     */
    @Suppress("TooGenericExceptionCaught") // A filter is the code of an application.
    private fun call(
        filter: ReadSideFilter<*>,
        message: Message,
        context: ReadSideContext
    ): Message? {
        @Suppress("UNCHECKED_CAST") // The filters are kept by the type of their messages.
        val typed = filter as ReadSideFilter<Message>
        try {
            return typed.filter(message, context)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw failureOf(filter, message, e)
        } catch (e: Exception) {
            throw failureOf(filter, message, e)
        }
    }

    /**
     * Creates the exception telling that the given filter failed on the given message.
     */
    private fun failureOf(
        filter: ReadSideFilter<*>,
        message: Message,
        cause: Exception
    ): IllegalStateException = IllegalStateException(
        "The read-side filter `${filter.javaClass.sourceName()}` failed on a message of" +
                " the type `${message.descriptorForType.fullName}`.", cause
    )

    /**
     * Filters the messages that the given one holds, in the order of the numbers of
     * its fields.
     *
     * @return The given message if the filters changed nothing, or its copy without
     *   the removed messages and with the changed ones.
     */
    private fun withHeldFiltered(parent: Message): @NonValidated Message {
        var builder: Message.Builder? = null
        for ((field, value) in parent.allFields) {
            if (field.javaType != MESSAGE) {
                continue
            }
            val result = when {
                field.isMapField -> entries(parent, field, value)
                field.isRepeated -> items(parent, field, value)
                else -> held(value as Message, parent, ReadSideField(field.name))
            }
            if (result !== value) {
                val changed = builder ?: parent.toBuilder().also { builder = it }
                if (result == null) changed.clearField(field) else changed.setField(field, result)
            }
        }
        return builder?.buildPartial() ?: parent
    }

    /**
     * Filters the items of a repeated field, in the order of their indexes.
     *
     * @return The given list if the filters changed nothing, or the list of the kept items.
     */
    private fun items(parent: Message, field: FieldDescriptor, value: Any): List<Message> {
        @Suppress("UNCHECKED_CAST") // A repeated field of the message type holds messages.
        val items = value as List<Message>
        val kept = items.mapIndexedNotNull { index, item ->
            held(item, parent, ReadSideField(field.name, index = index))
        }
        return if (kept.sameAs(items)) items else kept
    }

    /**
     * Filters the values of a map field, in the order of their keys.
     *
     * A map of values that are not messages has nothing to filter.
     *
     * @return The given list of entries if the filters changed nothing, or the list of
     *   the kept entries.
     */
    private fun entries(
        parent: Message,
        field: FieldDescriptor,
        value: Any
    ): List<MapEntry<Any, Any>> {
        @Suppress("UNCHECKED_CAST") // Reflection gives a map field as the list of its entries.
        val entries = value as List<MapEntry<Any, Any>>
        if (field.messageType.findFieldByName(MAP_VALUE).javaType != MESSAGE) {
            return entries
        }
        val sorted = entries.sortedWith(compareBy { it.key as Comparable<*> })
        val kept = sorted.mapNotNull { entry ->
            val message = entry.value as Message
            val result = held(message, parent, ReadSideField(field.name, key = entry.key))
            when {
                result == null -> null
                result === message -> entry
                else -> entry.toBuilder().setValue(result).buildPartial()
            }
        }
        return if (kept.sameAs(sorted)) entries else kept
    }

    private companion object {

        /**
         * The name of the field that holds the value in an entry of a Protobuf map.
         */
        const val MAP_VALUE = "value"
    }
}

/**
 * The context of one call to a [ReadSideFilter].
 */
private class FilterContext(
    override val operation: ReadSideOperation,
    override val producingContext: BoundedContextName?,
    override val eventContext: EventContext?,
    override val parent: Message?,
    override val field: ReadSideField?
) : ReadSideContext
