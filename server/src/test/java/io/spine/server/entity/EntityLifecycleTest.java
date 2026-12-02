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

package io.spine.server.entity;

import com.google.common.collect.ImmutableSet;
import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Timestamp;
import io.spine.base.Identifier;
import io.spine.base.Time;
import io.spine.core.EventId;
import io.spine.core.MessageId;
import io.spine.core.Origin;
import io.spine.protobuf.AnyPacker;
import io.spine.server.aggregate.model.AggregateClass;
import io.spine.server.entity.given.entity.TestAggregate;
import io.spine.server.entity.model.EntityClass;
import io.spine.system.server.MemoizingWriteSide;
import io.spine.system.server.NoOpSystemWriteSide;
import io.spine.system.server.event.EntityCreated;
import io.spine.system.server.event.EntityStateChanged;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.testing.NullPointerTester.Visibility.PACKAGE;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.option.EntityOption.Kind.ENTITY;
import static io.spine.protobuf.AnyPacker.pack;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("`EntityLifecycle` should")
class EntityLifecycleTest {

    private static final EntityClass<?> TEST_ENTITY_CLASS =
            AggregateClass.asAggregateClass(TestAggregate.class);

    @Test
    @DisplayName("not allow nulls in Builder")
    void nullTolerance() {
        new NullPointerTester()
                .setDefault(EntityClass.class, TEST_ENTITY_CLASS)
                .setDefault(Object.class, 42)
                .testInstanceMethods(EntityLifecycle.newBuilder(), PACKAGE);
    }

    @Test
    @DisplayName("be built from the write side, the entity type, and the entity ID")
    void buildFromRequiredProperties() {
        var lifecycle = EntityLifecycle.newBuilder()
                .setSystemWriteSide(NoOpSystemWriteSide.INSTANCE)
                .setEntityType(TEST_ENTITY_CLASS)
                .setEntityId("sample-id")
                .build();
        assertNotNull(lifecycle);
    }

    @Test
    @DisplayName("post the system events of entity creation and state change")
    void postSystemEvents() {
        var writeSide = MemoizingWriteSide.singleTenant();
        var entityId = 42;
        var lifecycle = EntityLifecycle.newBuilder()
                .setEntityId(entityId)
                .setEntityType(TEST_ENTITY_CLASS)
                .setSystemWriteSide(writeSide)
                .build();
        lifecycle.onEntityCreated(ENTITY);
        assertThat(writeSide.lastSeenEvent().message())
                .isInstanceOf(EntityCreated.class);

        var previousRecord = EntityRecord.newBuilder()
                .setEntityId(Identifier.pack(entityId))
                .setState(pack(Timestamp.getDefaultInstance()))
                .build();
        var newRecord = previousRecord.toBuilder()
                .setState(pack(Time.currentTime()))
                .build();
        var change = EntityRecordChange.newBuilder()
                .setPreviousValue(previousRecord)
                .setNewValue(newRecord)
                .build();
        var causeEventId = EventId.newBuilder()
                .setValue("test event ID")
                .build();
        var causeMessage = MessageId.newBuilder()
                .setId(AnyPacker.pack(causeEventId))
                .setTypeUrl("example.com/test.Event")
                .buildPartial();
        lifecycle.onStateChanged(change,
                                 ImmutableSet.of(causeMessage),
                                 Origin.getDefaultInstance());
        assertThat(writeSide.lastSeenEvent().message())
                .isInstanceOf(EntityStateChanged.class);
    }
}
