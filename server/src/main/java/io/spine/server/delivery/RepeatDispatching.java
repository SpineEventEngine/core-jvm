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
import io.spine.base.Error;

/**
 * Specifies the way to repeat the dispatching of {@code InboxMessage}s.
 *
 * @see FailedReception#FailedReception(InboxMessage, Error, Conveyor, RepeatDispatching)
 */
@Internal
@FunctionalInterface
public interface RepeatDispatching {

    /**
     * Dispatches the message one more time.
     */
    void dispatchAgain();
}
