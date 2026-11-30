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

import com.google.common.collect.ImmutableSet
import io.spine.annotation.Internal
import io.spine.server.entity.model.StateClass

/**
 * A dispatcher that takes the updates of entity states.
 *
 * An [EventDispatcher] implements this interface too when it takes the updates of entity states.
 * The dispatcher takes the updates of a state from the Bounded Context that serves the entity,
 * whichever context it is, unless it
 * [takes no events of other contexts][EventDispatcher.takesEventsOfOtherContexts].
 * The updates come as `EntityStateChanged` events, so the
 * [event classes][EventDispatcher.eventClasses] of the dispatcher include `EntityStateChanged`.
 */
@Internal
public interface StateUpdateDispatcher {

    /**
     * Obtains the entity states whose updates this dispatcher takes.
     */
    public fun stateClasses(): ImmutableSet<StateClass<*>>
}
