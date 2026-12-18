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

package io.spine.server.tenant;

import io.spine.annotation.Internal;
import io.spine.core.Event;

/**
 * A tenant-aware operation performed in relation to an event.
 */
@Internal
public abstract class EventOperation extends TenantAwareOperation {

    /**
     * The event because of which the operation is performed.
     */
    private final Event event;

    /**
     * Creates an instance of the operation on the tenant related to the event.
     *
     * @param event the event from which to obtain the tenant ID
     */
    protected EventOperation(Event event) {
        super(event.tenant());
        this.event = event;
    }

    /**
     * Obtains the ID of the event.
     */
    protected Event getEvent() {
        return event;
    }
}
