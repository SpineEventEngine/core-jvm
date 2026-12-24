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

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Timestamp;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.protobuf.util.Durations.fromSeconds;
import static com.google.protobuf.util.Timestamps.add;
import static com.google.protobuf.util.Timestamps.subtract;
import static io.spine.base.Time.currentTime;
import static io.spine.server.delivery.given.TestInboxMessages.catchingUp;
import static io.spine.server.delivery.given.TestInboxMessages.delivered;
import static io.spine.server.delivery.given.TestInboxMessages.toDeliver;

@DisplayName("`CleanupStation` should")
class CleanupStationTest extends AbstractStationTest {

    @Override
    Station newStation(DeliveryAction action) {
        return new CleanupStation();
    }

    @Test
    @DisplayName("remove the messages in `DELIVERED` status")
    void removeDeliveredMessages() {
        var delivered = delivered(targetOne, type);
        var deliveredToAnotherTarget = delivered(targetTwo, type);
        var catchingUp = catchingUp(targetTwo, type);
        var toDeliver = toDeliver(targetOne, type);
        var conveyor = new Conveyor(
                ImmutableList.of(delivered, deliveredToAnotherTarget, catchingUp, toDeliver),
                new DeliveredMessagesCache()
        );

        Station station = new CleanupStation();
        var result = station.process(conveyor);

        assertDeliveredCount(result, 0);

        assertContainsExactly(conveyor.removals(),
                              // expected:
                              delivered, deliveredToAnotherTarget);

        assertContainsExactly(conveyor.iterator(),
                              // expected:
                              catchingUp, toDeliver);
    }

    @Test
    @DisplayName("keep the messages in `DELIVERED` status if they have `keep_until` in future" +
            "and remove `DELIVERED` messages if their `keep_until` is in the past")
    void considerKeepUntilWhenRemoving() {
        var deliveredKeepTillFuture = keepUntil(
                delivered(targetOne, type), add(currentTime(), fromSeconds(10))
        );
        var deliveredKeepUntilPastTime = keepUntil(
                delivered(targetTwo, type), subtract(currentTime(), fromSeconds(5))
        );
        var conveyor = new Conveyor(
                ImmutableList.of(deliveredKeepTillFuture, deliveredKeepUntilPastTime),
                new DeliveredMessagesCache()
        );

        Station station = new CleanupStation();
        var result = station.process(conveyor);
        assertDeliveredCount(result, 0);

        assertContainsExactly(conveyor.removals(),
                              // expected:
                              deliveredKeepUntilPastTime);

        assertContainsExactly(conveyor.iterator(),
                              // expected:
                              deliveredKeepTillFuture);
    }

    private static InboxMessage keepUntil(InboxMessage message, Timestamp tillWhen) {
        return message.toBuilder()
                        .setKeepUntil(tillWhen)
                        .build();
    }
}
