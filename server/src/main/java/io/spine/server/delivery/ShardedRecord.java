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

import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;

/**
 * A Protobuf {@link com.google.protobuf.Message Message} used for storage in a sharded environment.
 */
@GeneratedMixin
@Internal
public interface ShardedRecord extends Message {

    /**
     * Returns the index of the shard in which this record resides.
     */
    ShardIndex shardIndex();

    /**
     * Returns the moment of time, when the message was originally received to be sharded.
     *
     * <p>This is not the time of storing the record, but the time of the message originating in
     * the subsystem, which stores data splitting it into shards.
     */
    @SuppressWarnings("override")   // Implemented in the Protobuf-generated code.
    Timestamp getWhenReceived();
}
