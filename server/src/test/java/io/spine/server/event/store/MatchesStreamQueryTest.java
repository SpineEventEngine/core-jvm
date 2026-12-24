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

package io.spine.server.event.store;

import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Message;
import io.spine.base.FieldFilter;
import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;
import io.spine.server.event.EventFilter;
import io.spine.server.event.EventStreamQuery;
import io.spine.test.event.ProjectCreated;
import io.spine.test.event.ProjectId;
import io.spine.testing.server.TestEventFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.base.Identifier.newUuid;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`MatchesStreamQuery` should")
class MatchesStreamQueryTest {

    private static final String FIELD_NAME = "spine.test.event.ProjectCreated.project_id";

    private static final TestEventFactory eventFactory =
            TestEventFactory.newInstance(MatchesStreamQueryTest.class);

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        var predicate = new MatchesStreamQuery(EventStreamQuery.getDefaultInstance());

        new NullPointerTester()
                .setDefault(Event.class, Event.getDefaultInstance())
                .testAllPublicInstanceMethods(predicate);
    }

    @Test
    @DisplayName("match proper records")
    void matchProperRecords() {
        var properValue = generate();
        var event = eventWith(properValue);
        var predicate = queryWith(FIELD_NAME, properValue);
        assertTrue(predicate.test(event));
    }

    @Test
    @DisplayName("not match improper records")
    void notMatchImproperRecords() {
        var properField = generate();
        var wrongValue = ProjectId.newBuilder()
                .setId("some-random-project")
                .build();
        var event = eventWith(wrongValue);
        var predicate = queryWith(FIELD_NAME, properField);
        assertFalse(predicate.test(event));
    }

    private static MatchesStreamQuery queryWith(String fieldPath, Message field) {
        var filter = FieldFilter.newBuilder()
                .setFieldPath(fieldPath)
                .addValue(AnyPacker.pack(field))
                .build();
        var eventFilter = EventFilter.newBuilder()
                .addEventFieldFilter(filter)
                .build();
        var query = EventStreamQuery.newBuilder()
                .addFilter(eventFilter)
                .build();
        var predicate = new MatchesStreamQuery(query);
        return predicate;
    }

    private static Event eventWith(ProjectId fieldValue) {
        var eventMsg = eventMessage(fieldValue);
        return eventFactory.createEvent(eventMsg);
    }

    private static ProjectCreated eventMessage(ProjectId value) {
        return ProjectCreated.newBuilder()
                .setProjectId(value)
                .build();
    }

    private static ProjectId generate() {
        return ProjectId.newBuilder()
                .setId(newUuid())
                .build();
    }
}
