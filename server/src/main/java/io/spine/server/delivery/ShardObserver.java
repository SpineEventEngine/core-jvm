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

import io.spine.annotation.SPI;

/**
 * An abstract base for observers of the updates made to the contents of shards.
 */
@SPI
public interface ShardObserver {

    /**
     * A callback executed once the message was written into the shard.
     *
     * <p>Allows the descendants to react upon this update. E.g. by scheduling a delivery from
     * the shard with the specified index.
     *
     * @param update
     *         the message with which some shard was updated
     */
    void onMessage(InboxMessage update);
}
