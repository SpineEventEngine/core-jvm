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
import io.spine.test.event.EBProjectArchived;

public class EBProjectArchivedSubscriber extends AbstractSubscriber {

    private Message eventMessage;

    @Subscribe
    void on(EBProjectArchived message, EventContext ignored) {
        this.eventMessage = message;
    }

    public Message getEventMessage() {
        return eventMessage;
    }
}
