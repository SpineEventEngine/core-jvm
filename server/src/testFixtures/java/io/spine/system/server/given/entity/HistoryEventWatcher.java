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

package io.spine.system.server.given.entity;

import com.google.common.collect.ImmutableSet;
import io.spine.server.type.EventClass;
import io.spine.system.server.event.CommandDispatchedToHandler;
import io.spine.system.server.event.EntityArchived;
import io.spine.system.server.event.EntityCreated;
import io.spine.system.server.event.EntityDeleted;
import io.spine.system.server.event.EntityRestored;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.system.server.event.EntityUnarchived;
import io.spine.system.server.event.EventDispatchedToReactor;
import io.spine.system.server.event.EventDispatchedToSubscriber;
import io.spine.system.server.given.AbstractEventAccumulator;

/**
 * Accumulates the entity history events.
 */
public class HistoryEventWatcher extends AbstractEventAccumulator {

    @Override
    public ImmutableSet<EventClass> eventClasses() {
        return EventClass.setOf(
                CommandDispatchedToHandler.class,
                EntityArchived.class,
                EntityCreated.class,
                EntityDeleted.class,
                EntityRestored.class,
                EntityStateChanged.class,
                EntityUnarchived.class,
                EventDispatchedToReactor.class,
                EventDispatchedToSubscriber.class,
                EntityCreated.class
        );
    }
}
