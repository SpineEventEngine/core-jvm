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

import com.google.protobuf.Duration;
import io.spine.annotation.SPI;
import io.spine.server.NodeId;

/**
 * The registry of the shard indexes along with the identifiers of the nodes, which
 * process the messages corresponding to each index.
 */
@SPI
public interface ShardedWorkRegistry {

    /**
     * Picks up the shard at a given index to process.
     *
     * <p>This action is intended to be exclusive, i.e. a single shard may be served
     * by a single application node at a given moment of time.
     *
     * <p>In case of a successful operation, an instance of {@link PickUpOutcome} containing
     * {@code ShardSessionRecord} is returned. The worker node that obtained the session
     * should release {@link #release(ShardSessionRecord) release()} the session
     * at the end of its work.
     *
     * <p>If the shard at a given index is already picked up by some node,
     * a {@link PickUpOutcome} containing {@link ShardAlreadyPickedUp} is returned. This outcome
     * contains information about the {@code WorkerId} of the worker owning the session
     * at the moment, and a {@code Timestamp} telling when the shard was picked up.
     *
     * @param index
     *         the index of the shard to pick up for processing
     * @param node
     *         the identifier of the node for which to pick the shard
     * @return outcome of the operation
     */
    PickUpOutcome pickUp(ShardIndex index, NodeId node);

    /**
     * Ends the given {@code session} and releases the picked up shard, making it available
     * for picking up again.
     *
     * @param session
     *         a session to end
     */
    void release(ShardSessionRecord session);

    /**
     * Clears up the recorded {@code NodeId}s from the session records if there was no activity
     * for longer than the passed {@code inactivityPeriod}.
     *
     * <p>It may be handy if an application node hangs or gets killed — so that it is not able
     * to complete the session in a conventional way.
     *
     * @param inactivityPeriod
     *         the duration of the period after which the session is considered expired
     * @return the indexes of shards whose sessions have been released
     */
    Iterable<ShardIndex> releaseExpiredSessions(Duration inactivityPeriod);
}
