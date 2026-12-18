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

import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;
import io.spine.test.event.ProjectId;
import io.spine.testing.server.TestEventFactory;

import static io.spine.server.event.given.bus.EventBusTestEnv.PROJECT_ID;

public class GivenEvent {

    private static final TestEventFactory factory =
            TestEventFactory.newInstance(AnyPacker.pack(PROJECT_ID), GivenEvent.class);

    private GivenEvent() {
    }

    private static TestEventFactory eventFactory() {
        return factory;
    }

    public static Event projectCreated() {
        return projectCreated(PROJECT_ID);
    }

    public static Event projectStarted() {
        var msg = GivenEventMessage.projectStarted();
        var event = eventFactory().createEvent(msg);
        return event;
    }

    public static Event projectCreated(ProjectId projectId) {
        var msg = GivenEventMessage.projectCreated(projectId);
        var event = eventFactory().createEvent(msg);
        return event;
    }
}
