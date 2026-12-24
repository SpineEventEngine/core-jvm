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

package io.spine.system.server.event;

import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.core.MessageId;
import io.spine.core.Signal;
import io.spine.system.server.EntityTypeName;

/**
 * A common interface for system events that state that a signal has been dispatched.
 *
 * @param <S>
 *         the type of the signal
 */
@Internal
@SuppressWarnings("override") // Overridden in generated code.
public interface SignalDispatchedMixin<S extends Signal<?, ?, ?>> extends Message {

    /**
     * Obtains the dispatched signal.
     */
    S getPayload();

    /**
     * Obtains the dispatching target.
     */
    MessageId getReceiver();

    /**
     * Obtains the name of the entity class in the implementation language.
     */
    EntityTypeName getEntityType();
}
