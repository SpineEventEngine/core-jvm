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

import com.google.common.testing.EqualsTester;
import io.spine.base.Time;
import io.spine.core.Command;
import io.spine.test.delivery.DCreateTask;
import io.spine.testing.client.TestActorRequestFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.protobuf.util.Durations.fromSeconds;
import static com.google.protobuf.util.Timestamps.subtract;
import static io.spine.server.delivery.given.TestInboxMessages.toDeliver;

@DisplayName("`DispatchingId` should")
class DispatchingIdTest {

    private final TestActorRequestFactory factory =
            new TestActorRequestFactory(DispatchingIdTest.class);

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        var now = Time.currentTime();
        var inPast = subtract(now, fromSeconds(1));
        var commandA = command("Target A");
        var commandB = command("Target B");

        var messageOne = new DispatchingId(toDeliver(commandA, now));
        var anotherMessageOne = new DispatchingId(toDeliver(commandA, now));
        var messageOneFromPast = new DispatchingId(toDeliver(commandA, inPast));

        var messageTwo = new DispatchingId(toDeliver(commandB, now));
        var messageTwoFromPast = new DispatchingId(toDeliver(commandB, inPast));

        new EqualsTester().addEqualityGroup(messageOne, anotherMessageOne, messageOneFromPast)
                          .addEqualityGroup(messageTwo, messageTwoFromPast)
                          .testEquals();
    }

    private Command command(String taskId) {
        return factory.createCommand(DCreateTask.newBuilder()
                                                .setId(taskId)
                                                .build());
    }
}
