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

import io.spine.annotation.Internal;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.entity.Repository;
import io.spine.server.type.SignalEnvelope;

/**
 * An endpoint for messages delivered to an abstract target.
 *
 * @param <I>
 *         the type of target identifier
 * @param <M>
 *         the type of message envelope being delivered
 */
@Internal
public interface MessageEndpoint<I, M extends SignalEnvelope<?, ?, ?>> {

    /**
     * Dispatches the message to the target with the passed ID.
     *
     * @param targetId
     *         the identifier of a target
     */
    DispatchOutcome dispatchTo(I targetId);

    /**
     * The callback invoked if the handled signal is a duplicate.
     *
     * @param target
     *         the target entity
     * @param envelope
     *         the handled signal
     */
    void onDuplicate(I target, M envelope);

    /**
     * Obtains the repository that manages the target entities.
     */
    Repository<I, ?> repository();
}
