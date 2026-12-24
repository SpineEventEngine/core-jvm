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

package io.spine.server.delivery;

/**
 * Listens to start and end of the {@code Inbox} batch delivery.
 *
 * <p>When the consequent messages in the {@code Inbox} are targeting the same entity,
 * the delivery may be optimized by using either the same transaction or caching the storage
 * operations while the batch is delivered.
 *
 * <p>The implementing classes may define their own behavior and react upon such use cases.
 *
 * @param <I>
 *         the type of delivery targets
 */
public interface BatchDeliveryListener<I> {

    /**
     * Invoked before the batch delivery to the target with the given ID is started.
     *
     * @param id
     *         the ID of the delivery target
     */
    void onStart(I id);

    /**
     * Invoked after the batch delivery to the target with the given ID is ended.
     *
     * @param id
     *         the ID of the delivery target
     */
    void onEnd(I id);
}
