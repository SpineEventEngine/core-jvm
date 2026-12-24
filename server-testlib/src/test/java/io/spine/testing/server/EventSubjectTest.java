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

package io.spine.testing.server;

import com.google.common.truth.Subject;
import io.spine.base.EventMessage;
import io.spine.core.Event;
import io.spine.testing.server.given.entity.TuTaskId;
import io.spine.testing.server.given.entity.event.TuCommentAdded;
import io.spine.testing.server.given.entity.event.TuTaskCreated;
import org.junit.jupiter.api.DisplayName;

import static io.spine.base.Identifier.newUuid;
import static io.spine.testing.server.EventSubject.events;

@DisplayName("`EventSubject` should")
class EventSubjectTest extends EmittedMessageSubjectTest<EventSubject, Event, EventMessage> {

    private static final TestEventFactory events =
            TestEventFactory.newInstance(EventSubjectTest.class);

    @Override
    protected Subject.Factory<EventSubject, Iterable<Event>> subjectFactory() {
        return events();
    }

    @Override
    Event createMessage() {
        var taskId = generateTaskId();
        var event = TuCommentAdded.newBuilder()
                .setId(taskId)
                .build();
        return newEvent(event);
    }

    @Override
    Event createAnotherMessage() {
        var taskId = generateTaskId();
        var event = TuTaskCreated.newBuilder()
                .setId(taskId)
                .build();
        return newEvent(event);
    }

    private static Event newEvent(EventMessage msg) {
        return events.createEvent(msg);
    }

    private static TuTaskId generateTaskId() {
        return TuTaskId.newBuilder()
                .setValue(newUuid())
                .build();
    }
}
