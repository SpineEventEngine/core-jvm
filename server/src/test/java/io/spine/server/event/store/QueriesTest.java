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

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.core.Event;
import io.spine.query.Column;
import io.spine.query.ComparisonOperator;
import io.spine.query.SubjectParameter;
import io.spine.server.event.EventFilter;
import io.spine.server.event.EventStreamQuery;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.testing.NullPointerTester.Visibility.PACKAGE;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Time.currentTime;
import static io.spine.query.ComparisonOperator.GREATER_OR_EQUALS;
import static io.spine.query.ComparisonOperator.GREATER_THAN;
import static io.spine.query.ComparisonOperator.LESS_THAN;
import static io.spine.query.LogicalOperator.AND;
import static io.spine.query.LogicalOperator.OR;
import static io.spine.server.event.store.EventColumn.created;
import static io.spine.server.event.store.Queries.convert;

@DisplayName("`Queries` should")
class QueriesTest extends UtilityClassTest<Queries> {

    QueriesTest() {
        super(Queries.class, PACKAGE);
    }

    @Test
    @DisplayName("convert an empty query to an empty `RecordQuery`")
    void convertEmptyQuery() {
        var query = EventStreamQuery.newBuilder()
                                                 .build();
        var result = convert(query);
        var subject = result.subject();
        assertThat(subject.id().values())
                .isEmpty();
        var rootPredicate = subject.predicate();
        assertThat(rootPredicate.allParams()).isEmpty();
        assertThat(rootPredicate.children()).isEmpty();
    }

    @Test
    @DisplayName("convert the time-constrained query to the corresponding `RecordQuery`")
    void convertTimeConstrainedQuery() {
        var startTime = Timestamps.fromSeconds(0);
        var endTime = currentTime();
        var query = EventStreamQuery.newBuilder()
                .setAfter(startTime)
                .setBefore(endTime)
                .build();
        var result = convert(query);
        var subject = result.subject();
        var rootPredicate = subject.predicate();
        assertThat(rootPredicate.children()).isEmpty();

        assertThat(rootPredicate.operator()).isEqualTo(AND);
        var params = rootPredicate.parameters();
        assertThat(params).hasSize(2);

        var greaterThanParam = params.get(0);
        assertCreatedColumnQueried(greaterThanParam, GREATER_THAN, startTime);

        var lessThanParam = params.get(1);
        assertCreatedColumnQueried(lessThanParam, LESS_THAN, endTime);

    }

    @Test
    @DisplayName("convert the non-strict lower time bound to the corresponding `RecordQuery`")
    void convertSinceQuery() {
        var since = currentTime();
        var query = EventStreamQuery.newBuilder()
                .setSince(since)
                .build();
        var result = convert(query);
        var rootPredicate = result.subject()
                                  .predicate();
        var params = rootPredicate.parameters();
        assertThat(params).hasSize(1);

        var greaterOrEqualsParam = params.get(0);
        assertCreatedColumnQueried(greaterOrEqualsParam, GREATER_OR_EQUALS, since);
    }

    private static void assertCreatedColumnQueried(
            SubjectParameter<Event, ? extends Column<Event, ?>, ?> parameter,
            ComparisonOperator operator, Timestamp value) {
        assertThat(parameter.operator())
                .isEqualTo(operator);
        assertThat(parameter.column().name())
                .isEqualTo(created.name());
        assertThat(parameter.value())
                .isEqualTo(value);
    }

    @Test
    @DisplayName("convert the event-type query to the corresponding `RecordQuery`")
    void convertEventTypeConstrainedQuery() {
        var somethingHappened = " com.acme.SomethingHappened ";
        var somethingElseHappened = "com.acme.SomethingElseHappened";
        var firstFilter = filterForType(somethingHappened);
        var secondFilter = filterForType(somethingElseHappened);
        var invalidFilter = filterForType("   ");
        var query = EventStreamQuery.newBuilder()
                .addFilter(firstFilter)
                .addFilter(secondFilter)
                .addFilter(invalidFilter)
                .build();
        var result = convert(query);

        var subject = result.subject();
        var root = subject.predicate();
        assertThat(root.operator()).isEqualTo(OR);

        var params = root.allParams();
        assertParamValue(params, 0, somethingHappened.trim());
        assertParamValue(params, 1, somethingElseHappened);
    }

    private static void
    assertParamValue(ImmutableList<SubjectParameter<?, ?, ?>> params, int index, String expected) {
        var parameter = params.get(index);
        assertThat(parameter.value())
                .isEqualTo(expected);
    }

    private static EventFilter filterForType(String typeName) {
        return EventFilter.newBuilder()
                .setEventType(typeName)
                .build();
    }
}
