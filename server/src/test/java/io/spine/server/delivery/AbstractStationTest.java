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

package io.spine.server.delivery;

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Timestamp;
import io.spine.test.delivery.Calc;
import io.spine.test.delivery.DCounter;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.Stream;

import static com.google.common.truth.Truth.assertThat;
import static com.google.protobuf.util.Timestamps.compare;
import static java.util.stream.Collectors.toSet;

/**
 * An abstract base for the tests of {@link Station}s.
 */
@SuppressWarnings("OverloadedVarargsMethod")    // OK for the tests.
abstract class AbstractStationTest {

    static final String targetOne = "first-catching-up-target-ID";
    static final String targetTwo = "catching-up-target-ID";
    static final TypeName type = TypeName.of(DCounter.class);
    static final TypeName anotherType = TypeName.of(Calc.class);

    /**
     * Creates a new station of the tested type with the specified delivery action.
     */
    abstract Station newStation(DeliveryAction action);

    @Test
    @DisplayName("do nothing on an empty conveyor")
    void doNothingOnEmptyConveyor() {
        var action = new MemoizingAction();
        var station = newStation(action);
        var emptyConveyor = new Conveyor(new ArrayList<>(), new DeliveredMessagesCache());

        var result = station.process(emptyConveyor);
        assertDeliveredCount(result, 0);

        assertThat(action.passedMessages()).isNull();
    }

    static void assertContainsExactly(Iterator<InboxMessage> actual,
                                      InboxMessage... expected) {
        assertThat(ImmutableSet.copyOf(actual))
                .containsExactlyElementsIn(ImmutableSet.copyOf(expected));
    }

    static void assertContainsExactly(Collection<InboxMessage> actual,
                                      InboxMessage... expected) {
        assertThat(ImmutableSet.copyOf(actual))
                .containsExactlyElementsIn(ImmutableSet.copyOf(expected));
    }

    static void assertContainsExactly(Stream<InboxMessage> actual,
                                      InboxMessage... expected) {
        assertThat(actual.collect(toSet()))
                .containsExactlyElementsIn(ImmutableSet.copyOf(expected));
    }

    static void assertDeliveredCount(Station.Result result, int howMany) {
        assertThat(result.deliveredCount()).isEqualTo(howMany);
        assertThat(result.errors()
                         .hasErrors()).isFalse();
    }

    static void assertKeptForLonger(InboxMessageId id,
                                    Map<InboxMessageId, InboxMessage> remaindersById) {
        var message = remaindersById.get(id);
        assertThat(
                compare(message.getKeepUntil(), message.getWhenReceived())
        ).isGreaterThan(0);
    }

    static void assertNotKeptForLonger(InboxMessageId id,
                                    Map<InboxMessageId, InboxMessage> remaindersById) {
        var message = remaindersById.get(id);
        assertThat(message.getKeepUntil()).isEqualTo(Timestamp.getDefaultInstance());
    }
}
