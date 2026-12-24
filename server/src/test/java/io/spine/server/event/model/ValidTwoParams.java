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

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Message;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.event.model.given.subscriber.TestEventSubscriber;
import io.spine.test.reflect.event.RefProjectCreated;

import java.util.ArrayList;
import java.util.Collection;

/**
 * A class with a method that accepts event message and context.
 */
final class ValidTwoParams extends TestEventSubscriber {

    private final Collection<Message> handledMessages = new ArrayList<>();

    @Subscribe
    void handle(RefProjectCreated event, EventContext context) {
        handledMessages.add(event);
    }

    public ImmutableList<Message> handledMessages() {
        return ImmutableList.copyOf(handledMessages);
    }
}
