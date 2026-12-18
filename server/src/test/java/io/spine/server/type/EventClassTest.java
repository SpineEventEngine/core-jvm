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

import com.google.common.testing.NullPointerTester;
import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;
import io.spine.server.type.given.GivenEvent;
import io.spine.server.type.given.rejection.PhoneNotFound;
import io.spine.server.type.given.rejection.TestRejections;
import io.spine.test.server.envelope.event.ProjectCreated;
import io.spine.test.server.envelope.ProjectId;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`EventClass` should")
class EventClassTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicStaticMethods(EventClass.class);
    }

    @Nested
    @DisplayName("be constructed")
    class BeConstructed {

        @Test
        @DisplayName("from `TypeName` instance")
        void fromTypeName() {
            var typeName = TypeName.from(ProjectCreated.getDescriptor());
            var eventClass = EventClass.from(typeName);
            assertThat(eventClass.value()).isEqualTo(ProjectCreated.class);
        }

        @Test
        @DisplayName("from `Event` instance")
        void fromEvent() {
            var id = ProjectId.newBuilder()
                    .setId(newUuid())
                    .build();
            var projectCreated = ProjectCreated.newBuilder()
                    .setProjectId(id)
                    .build();
            var any = AnyPacker.pack(projectCreated);
            var event = Event.newBuilder()
                    .setId(GivenEvent.someId())
                    .setMessage(any)
                    .setContext(GivenEvent.context())
                    .build();
            var eventClass = EventClass.from(event);
            assertThat(eventClass.value()).isEqualTo(ProjectCreated.class);
        }
    }


    @Test
    @DisplayName("throw `IAE` when constructing from the name of a non-event type")
    @SuppressWarnings({"CheckReturnValue", "ResultOfMethodCallIgnored"})  /* Intentionally. */
    void throwOnNonEventType() {
        var typeName = TypeName.from(ProjectId.getDescriptor());
        assertThrows(IllegalArgumentException.class, () -> EventClass.from(typeName));
    }

    @Test
    @DisplayName("obtain the value by `RejectionThrowable` class")
    void byRejectionThrowable() {
        assertThat(EventClass.fromThrowable(PhoneNotFound.class).value())
                .isEqualTo(TestRejections.PhoneNotFound.class);
    }
}
