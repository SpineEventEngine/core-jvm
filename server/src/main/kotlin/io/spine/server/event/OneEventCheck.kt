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

package io.spine.server.event

import io.spine.server.bus.MessageDispatcher
import io.spine.string.joinBackticked

/**
 * Ensures that this dispatcher accepts exactly one event, as [Reaction] and [Policy] do.
 *
 * @throws IllegalStateException otherwise.
 */
internal fun MessageDispatcher<*, *>.checkAcceptsOneEvent() {
    val events = if (this is EventDispatcherDelegate) {
        events()
    } else {
        messageClasses()
    }
    check(events.size == 1) {
        "The class `${this::class.qualifiedName}` should accept exactly one event." +
                " Now it handles too many (${events.size}): [${events.joinBackticked()}]." +
                " Please use only `whenever()` method for producing outgoing messages."
    }
}
