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

package io.spine.client

import com.google.errorprone.annotations.CanIgnoreReturnValue
import com.google.protobuf.Message
import io.spine.base.EventMessage
import io.spine.client.Filters.extractFilters
import io.spine.type.requirePublished
import java.util.function.Consumer

/**
 * Configures one target of events in a subscription: the events that match it,
 * and the consumers of these events.
 *
 * A subscription may have several targets. The events that match a target go to
 * the consumers of this target.
 *
 * @param E The type of the events.
 * @see TopicRequest.event
 */
@Suppress("TooManyFunctions") // Most of them are overloads for the types of IDs and consumers.
public class EventTarget<E : EventMessage> internal constructor(
    private val type: Class<E>,
    private val builder: TopicBuilder
) {

    /**
     * The functions that create a consumer for the given subscription, in the order of
     * the `observe()` calls.
     */
    private val consumers = mutableListOf<(Subscription) -> EventConsumer<E>>()

    init {
        requirePublished(type)
    }

    /**
     * Makes the target match only the events that pass all the given filters.
     *
     * The filters may refer to the fields of the event message and of the event context.
     * See [EventFilter] for details.
     *
     * Replaces the filters given before.
     */
    @CanIgnoreReturnValue
    @Suppress("SpreadOperator") // The Java builder takes varargs; there are few filters.
    public fun where(vararg filter: EventFilter): EventTarget<E> = apply {
        builder.where(*extractFilters(filter))
    }

    /**
     * Makes the target match only the events that pass all the given filters.
     *
     * The filters may refer to the fields of the event message and of the event context.
     * See [CompositeEventFilter] for details.
     *
     * Replaces the filters given before.
     */
    @CanIgnoreReturnValue
    @Suppress("SpreadOperator") // The Java builder takes varargs; there are few filters.
    public fun where(vararg filter: CompositeEventFilter): EventTarget<E> = apply {
        builder.where(*extractFilters(filter))
    }

    /**
     * Makes the target match only the events with the given IDs.
     *
     * If there are no IDs, the target matches events whatever their IDs.
     */
    @CanIgnoreReturnValue
    public fun byId(ids: Iterable<*>): EventTarget<E> = apply {
        builder.byId(ids)
    }

    /**
     * Makes the target match only the events with the given IDs.
     */
    @CanIgnoreReturnValue
    public fun byId(vararg ids: Message): EventTarget<E> = byId(ids.asList())

    /**
     * Makes the target match only the events with the given IDs.
     */
    @CanIgnoreReturnValue
    public fun byId(vararg ids: String): EventTarget<E> = byId(ids.asList())

    /**
     * Makes the target match only the events with the given IDs.
     */
    @CanIgnoreReturnValue
    public fun byId(vararg ids: Int): EventTarget<E> = byId(ids.asList())

    /**
     * Makes the target match only the events with the given IDs.
     */
    @CanIgnoreReturnValue
    public fun byId(vararg ids: Long): EventTarget<E> = byId(ids.asList())

    /**
     * Adds a consumer of the messages of the events that match the target.
     */
    @CanIgnoreReturnValue
    public fun observe(consumer: Consumer<E>): EventTarget<E> =
        observe(EventConsumer.from(consumer))

    /**
     * Adds a consumer of the messages and the contexts of the events that match the target.
     */
    @CanIgnoreReturnValue
    public fun observe(consumer: EventConsumer<E>): EventTarget<E> = apply {
        consumers.add { consumer }
    }

    /**
     * Adds a consumer that also gets the subscription, so that it can cancel the subscription.
     */
    @CanIgnoreReturnValue
    public fun observe(consumer: SubscribedEventConsumer<E>): EventTarget<E> = apply {
        consumers.add { subscription -> consumer.of(subscription) }
    }

    /**
     * Builds the target of the topic, with the consumers of its events.
     *
     * @param consumingErrors The handler of errors thrown by the consumers,
     *   or `null` to log such errors.
     * @throws IllegalStateException If no consumer was added.
     * @throws IllegalArgumentException If the filters of the target are invalid.
     */
    @JvmName("toObserved")
    internal fun toObserved(consumingErrors: ConsumerErrorHandler<E>?): ObservedTarget {
        check(consumers.isNotEmpty()) {
            "The target of the type `${type.name}` has no consumers." +
                    " Please call `observe()` for the target."
        }
        val target = builder.buildTarget()
        target.checkValid()
        val added = consumers.toList()
        return ObservedTarget(target) { subscription ->
            val bound = EventConsumers.newBuilder<E>()
            added.forEach { bound.add(it(subscription)) }
            consumingErrors?.let { bound.onConsumingError(it) }
            EventTargetObserver(target, bound.build().toObserver())
        }
    }
}
