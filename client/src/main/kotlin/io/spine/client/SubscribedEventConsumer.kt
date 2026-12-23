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

import io.spine.base.EventMessage
import io.spine.core.EventContext

/**
 * Accepts an event message, its context, and the subscription that delivers the event.
 *
 * The consumer may cancel the subscription when it needs no more messages:
 * ```java
 * (event, context, subscription) -> {
 *     show(event);
 *     client.subscriptions().cancel(subscription);
 * }
 * ```
 *
 * The cancellation ends the delivery to all the consumers of the subscription.
 *
 * @param E The type of the event message.
 * @see Subscriptions.cancel
 */
public fun interface SubscribedEventConsumer<E : EventMessage> {

    /**
     * Accepts the event.
     *
     * @param event The event message.
     * @param context The context of the event.
     * @param subscription The subscription that delivers the event.
     */
    public fun accept(event: E, context: EventContext, subscription: Subscription)
}

/**
 * Creates the consumer that passes the given subscription to this one with every event.
 */
internal fun <E : EventMessage> SubscribedEventConsumer<E>.of(
    subscription: Subscription
): EventConsumer<E> = BoundEventConsumer(this, subscription)

/**
 * Passes events to the [delegate] together with the [subscription].
 *
 * This is a data class because [Consumers] tells the consumers apart by equality. So a consumer
 * added twice gets each message once, as other consumers do.
 */
private data class BoundEventConsumer<E : EventMessage>(
    private val delegate: SubscribedEventConsumer<E>,
    private val subscription: Subscription
) : EventConsumer<E> {

    override fun accept(event: E, context: EventContext) =
        delegate.accept(event, context, subscription)

    /**
     * Names the consumer supplied by the client code, for diagnostics.
     */
    override fun toString(): String = delegate.toString()
}
