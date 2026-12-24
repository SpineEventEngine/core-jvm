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

import io.spine.server.type.EventEnvelope;

/**
 * An endpoint that accepts events.
 *
 * @param <I>
 *         the type of target identifier
 */
public interface EventEndpoint<I> extends MessageEndpoint<I, EventEnvelope> {

    @Override
    default void onDuplicate(I target, EventEnvelope envelope) {
        repository().lifecycleOf(target)
                    .onDuplicateEvent(envelope);
    }
}
