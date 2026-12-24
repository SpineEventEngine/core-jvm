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

import io.spine.logging.WithLogging;
import io.spine.server.type.EventEnvelope;

import java.util.Optional;

/**
 * An interface common for model classes that subscribe to events.
 */
public interface SubscribingClass extends WithLogging {

    /**
     * Obtains a method that handles the passed class of events.
     *
     * @param event
     *         the event to obtain a method for
     */
    Optional<SubscriberMethod> subscriberOf(EventEnvelope event);
}
