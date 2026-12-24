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
 * Represents a scenario when the shard could not be picked because of
 * some {@code RuntimeException}.
 */
public final class RuntimeFailure extends FailedPickUp {

    private final RuntimeException exception;

    /**
     * Creates a new {@code RuntimeFailure}.
     *
     * @param shard
     *         a shard that could not be picked
     * @param exception
     *         an occurred exception
     * @param retry
     *         a way to retry delivery
     */
    RuntimeFailure(ShardIndex shard,
                   RuntimeException exception,
                   RetryDelivery retry) {
        super(shard, retry);
        checkNotNull(exception);
        this.exception = exception;
    }

    /**
     * Returns an {@code Action} that re-throws the occurred exception.
     */
    public Action propagate() {
        return () -> {
            throw exception;
        };
    }

    /**
     * Returns the occurred exception.
     */
    public RuntimeException exception() {
        return exception;
    }
}
