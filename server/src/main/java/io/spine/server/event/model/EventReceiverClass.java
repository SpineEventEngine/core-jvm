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

package io.spine.server.event.model;

import com.google.common.collect.ImmutableSet;
import io.spine.server.type.EventClass;

/**
 * Describes a class of objects that receive events.
 *
 * <p>A receiver takes the events of its types no matter which Bounded Context posts them.
 * The only exception is a subscription to an entity state, which takes the updates of
 * the state from the one context that serves the entity.
 */
public interface EventReceiverClass {

    /**
     * Obtains a set of event classes that this class receives.
     */
    ImmutableSet<EventClass> events();
}
