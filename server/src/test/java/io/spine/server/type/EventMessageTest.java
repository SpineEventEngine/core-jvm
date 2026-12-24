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

package io.spine.server.type;

import com.google.protobuf.Message;
import io.spine.base.Identifier;
import io.spine.core.Event;
import io.spine.core.EventId;
import io.spine.protobuf.AnyPacker;
import io.spine.server.type.given.GivenEvent;
import io.spine.test.server.envelope.ProjectId;
import io.spine.test.server.envelope.event.TaskAssigned;
import io.spine.test.server.envelope.TaskId;
import io.spine.validation.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.validation.Validate.check;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Event message should")
class EventMessageTest {

    @Test
    @DisplayName("valid")
    void valid() {
        var msg = TaskAssigned.newBuilder()
                .setId(newTaskId())
                .setProjectId(newProjectId())
                .setUserName("John Doe")
                .build();
        var event = event(msg);
        check(event);
    }

    @Test
    @DisplayName("not be invalid")
    void invalid() {
        var msg = TaskAssigned.newBuilder()
                .setId(newTaskId())
                .setProjectId(newProjectId())
                .buildPartial();
        var event = partiallyBuiltEvent(msg);
        assertThrows(ValidationException.class, () -> check(event));
    }

    private static TaskId newTaskId() {
        return TaskId.newBuilder()
                .setId(Identifier.newUuid())
                .build();
    }

    private static ProjectId newProjectId() {
        return ProjectId.newBuilder()
                .setId(Identifier.newUuid())
                .build();
    }

    private static Event event(Message message) {
        var builder = eventWithMsg(message);
        var result = builder.build();
        return result;
    }

    private static Event partiallyBuiltEvent(Message message) {
        var builder = eventWithMsg(message);
        var result = builder.buildPartial();
        return result;
    }

    private static Event.Builder eventWithMsg(Message message) {
        var id = EventId.newBuilder()
                .setValue(Identifier.newUuid())
                .build();
        var wrappedMessage = AnyPacker.pack(message);
        var context = GivenEvent.context();
        var builder = Event.newBuilder()
                .setId(id)
                .setMessage(wrappedMessage)
                .setContext(context);
        return builder;
    }
}
