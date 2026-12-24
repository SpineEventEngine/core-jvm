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

package io.spine.server.route;

import com.google.common.collect.ImmutableSet;
import com.google.common.testing.NullPointerTester;
import io.spine.core.EventContext;
import io.spine.core.MessageId;
import io.spine.protobuf.AnyPacker;
import io.spine.protobuf.TypeConverter;
import io.spine.server.given.context.switchman.LogState;
import io.spine.server.type.given.GivenEvent;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.testing.core.given.GivenVersion;
import io.spine.type.TypeName;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Time.currentTime;

@DisplayName("`StateUpdateRouting` should")
class StateUpdateRoutingTest {

    private static final EventContext emptyContext = EventContext.getDefaultInstance();

    @Test
    @DisplayName("not accept `null`s")
    void notAcceptNulls() {
        new NullPointerTester()
                .setDefault(EventContext.class, emptyContext)
                .testAllPublicInstanceMethods(StateUpdateRouting.newInstance(Long.class));
    }
    
    @Test
    @DisplayName("route messages with defined routes")
    void routeMessagesByRoutes() {
        var counterKey = "sample_key";
        var routing = StateUpdateRouting.newInstance(Long.class)
                .route(LogState.class, (log, context) ->
                        ImmutableSet.of((long) log.getCountersOrThrow(counterKey))
                );
        var counter = 42;
        var log = LogState.newBuilder()
                .putCounters(counterKey, counter)
                .build();
        var targets = routing.invoke(log, emptyContext);
        assertThat(targets).containsExactly((long)counter);
    }

    @Test
    @DisplayName("compose an `EventRoute` for `EntityStateChanged` events")
    void createEventRoute() {
        var counterKey = "test_key";
        var routing = StateUpdateRouting.newInstance(Long.class)
                .route(LogState.class, (log, context) ->
                               ImmutableSet.of((long) log.getCountersOrThrow(counterKey))
                );
        var counter = 42;
        var builder = LogState.newBuilder()
                .putCounters(counterKey, counter);
        var log = builder.build();
        var oldState = builder.putCounters(counterKey, 147).build();
        var entityId = entityId();
        var event = EntityStateChanged.newBuilder()
                .setEntity(entityId)
                .setOldState(AnyPacker.pack(oldState))
                .setNewState(AnyPacker.pack(log))
                .addSignalId(GivenEvent.arbitrary().messageId())
                .setWhen(currentTime())
                .build();
        var eventRoute = routing.eventRoute();
        var targets = eventRoute.invoke(event, emptyContext);
        assertThat(targets).containsExactly((long) counter);
    }

    @NonNull
    private static MessageId entityId() {
        return MessageId.newBuilder()
                .setId(TypeConverter.toAny(112))
                .setTypeName(TypeName.of(LogState.class).value())
                .setVersion(GivenVersion.withNumber(1))
                .build();
    }
}
