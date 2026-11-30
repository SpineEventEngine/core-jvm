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

package io.spine.server.event.given.bus;

import com.google.protobuf.Message;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.event.AbstractSubscriber;
import io.spine.test.event.ProjectCreated;

/**
 * Subscribes to the {@link ProjectCreated} event and remembers last event message and its context.
 */
public final class RememberingSubscriber extends AbstractSubscriber {

    private Message eventMessage;
    private EventContext eventContext;

    @Subscribe
    void on(ProjectCreated eventMsg, EventContext context) {
        this.eventMessage = eventMsg;
        this.eventContext = context;
    }

    public Message getEventMessage() {
        return eventMessage;
    }

    public EventContext getEventContext() {
        return eventContext;
    }
}
