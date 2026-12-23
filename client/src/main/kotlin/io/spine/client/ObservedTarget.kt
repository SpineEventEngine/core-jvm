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

/**
 * A target of a subscription topic, with the consumers of its messages.
 *
 * The topic needs the target before there is a subscription, while the consumers may need
 * the subscription. So the observer is created when the subscription is known.
 *
 * @property target The target of the topic.
 * @param createObserver Creates the observer that passes the updates of the target, which come
 *   through the given subscription, to the consumers.
 */
internal class ObservedTarget(
    val target: Target,
    private val createObserver: (Subscription) -> TargetObserver
) {

    /**
     * Creates the observer of the updates that come through the given subscription.
     */
    fun observerFor(subscription: Subscription): TargetObserver = createObserver(subscription)
}
