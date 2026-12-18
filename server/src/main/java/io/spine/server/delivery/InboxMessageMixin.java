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

import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;
import io.spine.core.TenantId;

import static io.spine.base.Identifier.newUuid;

/**
 * A mixin for {@link InboxMessage}.
 */
@GeneratedMixin
@Internal
public interface InboxMessageMixin extends ShardedRecord, InboxMessageOrBuilder {

    @Override
    default ShardIndex shardIndex() {
        return getId().getIndex();
    }

    /**
     * Returns the {@link TenantId} for the original {@linkplain #getPayloadCase() signal payload}.
     */
    default TenantId tenant() {
        return hasCommand()
                       ? getCommand().tenant()
                       : getEvent().tenant();
    }

    /**
     * Generates a new {@code InboxMessageId} with a auto-generated UUID and the given shard
     * index as parts.
     */
    static InboxMessageId generateIdWith(ShardIndex index) {
        return InboxMessageId.newBuilder()
                             .setUuid(newUuid())
                             .setIndex(index)
                             .build();
    }
}
