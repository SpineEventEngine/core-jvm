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

import io.spine.base.EntityState

/**
 * Accepts a state of an entity, and the subscription that delivers the state.
 *
 * The consumer may cancel the subscription when it needs no more messages:
 * ```java
 * (task, subscription) -> {
 *     render(task);
 *     client.subscriptions().cancel(subscription);
 * }
 * ```
 *
 * The cancellation ends the delivery to all the consumers of the subscription.
 *
 * @param S The type of the entity state.
 * @see Subscriptions.cancel
 */
public fun interface SubscribedStateConsumer<S : EntityState<*>> {

    /**
     * Accepts the entity state.
     *
     * @param state The state of the entity.
     * @param subscription The subscription that delivers the state.
     */
    public fun accept(state: S, subscription: Subscription)
}

/**
 * Creates the consumer that passes the given subscription to this one with every state.
 */
internal fun <S : EntityState<*>> SubscribedStateConsumer<S>.of(
    subscription: Subscription
): StateConsumer<S> = BoundStateConsumer(this, subscription)

/**
 * Passes entity states to the [delegate] together with the [subscription].
 *
 * This is a data class because [Consumers] tells the consumers apart by equality. So a consumer
 * added twice gets each message once, as other consumers do.
 */
private data class BoundStateConsumer<S : EntityState<*>>(
    private val delegate: SubscribedStateConsumer<S>,
    private val subscription: Subscription
) : StateConsumer<S> {

    override fun accept(state: S) = delegate.accept(state, subscription)

    /**
     * Names the consumer supplied by the client code, for diagnostics.
     */
    override fun toString(): String = delegate.toString()
}
