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

import com.google.errorprone.annotations.Immutable;
import io.spine.annotation.Internal;
import io.spine.base.EventMessage;

/**
 * An event that is always delivered via the shard, whose index is determined by the identifier
 * of this message.
 */
@Immutable
@Internal
public interface ShardEvent extends EventMessage {

    /**
     * Returns an identifier of the message.
     *
     * <p>Determines the shard through which this message is delivered.
     */
    @SuppressWarnings("override")   // Overrides are located in the Proto-generated code.
    ShardIndex getIndex();
}
