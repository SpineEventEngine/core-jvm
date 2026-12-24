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

package io.spine.server.delivery.given;

import com.google.protobuf.Duration;
import io.spine.server.NodeId;
import io.spine.server.delivery.PickUpOutcome;
import io.spine.server.delivery.ShardIndex;
import io.spine.server.delivery.ShardSessionRecord;
import io.spine.server.delivery.ShardedWorkRegistry;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * Throws the {@code IllegalStateException} on each operation.
 *
 * <p>Used in tests of error handling in {@code Delivery}.
 */
public final class ThrowingWorkRegistry implements ShardedWorkRegistry {

    private static final String MESSAGE =
            "Thrown from `ThrowingWorkRegistry` that always throws an exception.";

    @Override
    public PickUpOutcome pickUp(ShardIndex index, NodeId node) {
        throw newIllegalStateException(MESSAGE);
    }

    @Override
    public void release(ShardSessionRecord session) {
        throw newIllegalStateException(MESSAGE);
    }

    @Override
    public Iterable<ShardIndex> releaseExpiredSessions(Duration inactivityPeriod) {
        throw newIllegalStateException(MESSAGE);
    }
}
