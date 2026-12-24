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

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Represents a scenario when a shard could not be picked up,
 * as it's already picked up by another worker.
 */
public final class AlreadyPickedUp extends FailedPickUp {

    private final ShardAlreadyPickedUp alreadyPickedUp;

    /**
     * Creates a new {@code AlreadyPickedUp} instance.
     *
     * @param shard
     *         a shard that could not be picked
     * @param pickedUp
     *         a message containing info about the owner and the time when the shard was picked
     * @param retry
     *         a way to retry delivery
     */
    AlreadyPickedUp(ShardIndex shard,
                    ShardAlreadyPickedUp pickedUp,
                    RetryDelivery retry) {
        super(shard, retry);
        checkNotNull(pickedUp);
        alreadyPickedUp = pickedUp;
    }

    /**
     * Returns the outcome telling the shard was already picked up.
     */
    public ShardAlreadyPickedUp outcome() {
        return alreadyPickedUp;
    }
}
