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

package io.spine.server.type.given;

import com.google.protobuf.Message;
import io.spine.base.Identifier;
import io.spine.base.Time;
import io.spine.core.ActorContext;
import io.spine.core.CommandContext;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.core.EventId;
import io.spine.core.Origin;
import io.spine.core.TenantId;
import io.spine.protobuf.AnyPacker;
import io.spine.protobuf.TypeConverter;
import io.spine.test.server.envelope.event.ProjectCreated;
import io.spine.test.server.envelope.ProjectId;
import io.spine.testing.core.given.GivenUserId;

import static io.spine.base.Identifier.newUuid;

public class EventEnvelopeTestEnv {

    /** Prevents instantiation of this utility class. */
    private EventEnvelopeTestEnv() {
    }

    public static Event event(Message eventMessage) {
        return event(eventMessage, GivenEvent.context());
    }

    public static Event event(Message eventMessage, EventContext eventContext) {
        var eventIdBuilder = EventId.newBuilder()
                .setValue(newUuid());
        return Event.newBuilder()
                .setId(eventIdBuilder)
                .setMessage(AnyPacker.pack(eventMessage))
                .setContext(eventContext)
                .build();
    }

    public static CommandContext commandContext() {
        return CommandContext.newBuilder()
                .setActorContext(actorContext())
                .build();
    }

    public static ActorContext actorContext() {
        var tenantId = TenantId.newBuilder()
                .setValue(Identifier.newUuid())
                .build();
        return ActorContext.newBuilder()
                .setTenantId(tenantId)
                .setActor(GivenUserId.newUuid())
                .setTimestamp(Time.currentTime())
                .build();
    }

    public static ProjectCreated eventMessage() {
        var projectId = ProjectId.newBuilder()
                .setId(newUuid())
                .build();
        return ProjectCreated.newBuilder()
                .setProjectId(projectId)
                .build();
    }

    @SuppressWarnings("deprecation") // For backward compatibility.
    public static EventContext eventContext(CommandContext commandContext) {
        return contextBuilder()
                .setCommandContext(commandContext)
                .build();
    }

    @SuppressWarnings("deprecation") // For backward compatibility.
    public static EventContext eventContext(EventContext eventContext) {
        return contextBuilder()
                .setEventContext(eventContext)
                .build();
    }

    public static EventContext eventContext(Origin previousMessage) {
        return contextBuilder()
                .setPastMessage(previousMessage)
                .build();
    }

    public static EventContext eventContext(ActorContext importContext) {
        return contextBuilder()
                .setImportContext(importContext)
                .build();
    }

    private static EventContext.Builder contextBuilder() {
        var producerId = TypeConverter.toAny(GivenUserId.newUuid());
        return EventContext.newBuilder()
                .setTimestamp(Time.currentTime())
                .setProducerId(producerId);
    }
}
