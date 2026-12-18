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

import io.spine.core.ActorContext;
import io.spine.core.CommandContext;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.core.TenantId;
import io.spine.testing.core.given.GivenUserId;

import static io.spine.base.Time.currentTime;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.server.type.given.GivenEvent.message;

public class EventsTestEnv {

    /** Prevents instantiation of this utility class. */
    private EventsTestEnv() {
    }

    public static CommandContext commandContext(TenantId id) {
        var actorContext = ActorContext.newBuilder()
                .setTenantId(id)
                .setActor(GivenUserId.newUuid())
                .setTimestamp(currentTime())
                .build();
        var result = CommandContext.newBuilder()
                .setActorContext(actorContext)
                .build();
        return result;
    }

    public static TenantId tenantId() {
        var value = EventsTestEnv.class.getName();
        return TenantId.newBuilder()
                .setValue(value)
                .build();
    }

    public static Event event(EventContext context) {
        return Event.newBuilder()
                .setId(GivenEvent.someId())
                .setMessage(pack(message()))
                .setContext(context)
                .build();
    }
}
