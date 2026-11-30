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

package io.spine.server.entity.model;

import com.google.common.collect.ImmutableSet;

/**
 * A class that can {@linkplain io.spine.core.Subscribe subscribe} to updates of entity states.
 *
 * <p>Instances of the class take the updates of a state from the Bounded Context that
 * serves the entity, whichever context it is.
 */
public interface StateSubscribingClass {

    /**
     * Obtains the entity states to which the class is subscribed.
     */
    ImmutableSet<StateClass<?>> states();

    /**
     * Verifies if this class is {@linkplain io.spine.core.Subscribe subscribed} to updates of
     * entity states.
     */
    default boolean subscribesToStates() {
        return !states().isEmpty();
    }
}
