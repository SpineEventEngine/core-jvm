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

package io.spine.server.bus;

import io.spine.server.bus.given.stock.JowDonsIndex;
import io.spine.server.bus.given.stock.ShareAggregate;
import io.spine.test.bus.Buy;
import io.spine.test.bus.Sell;
import io.spine.test.bus.ShareId;
import io.spine.testing.SlowTest;
import io.spine.testing.server.blackbox.BlackBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Stream;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static com.google.common.util.concurrent.Uninterruptibles.sleepUninterruptibly;
import static io.spine.base.Identifier.newUuid;
import static java.util.concurrent.Executors.newFixedThreadPool;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SlowTest
@DisplayName("When posting commands in parallel")
class DispatchingQueueSynchronisationTest {

    @Test
    @DisplayName("`Bus` should not lock with its system counterpart")
    void deadlock() throws InterruptedException {
        var executor = (ThreadPoolExecutor) newFixedThreadPool(10);
        try (var context = BlackBox.singleTenantWith(
                ShareAggregate.class,
                new JowDonsIndex.Repository())
        ) {
            var taskCount = 10;
            var shares =
                    Stream.generate(() -> ShareId.newBuilder()
                                  .setValue(newUuid())
                                  .build())
                          .limit(taskCount)
                          .collect(toImmutableList());
            shares.forEach(share -> executor.execute(() -> {
                var buy = Buy.newBuilder()
                        .setShare(share)
                        .setAmount(42)
                        .build();
                context.receivesCommand(buy);
                sleepUninterruptibly(Duration.ofSeconds(1));
                var sell = Sell.newBuilder()
                        .setShare(share)
                        .setAmount(12)
                        .build();
                context.receivesCommand(sell);
            }));
            executor.awaitTermination(5, SECONDS);
            assertEquals(shares.size(), executor.getCompletedTaskCount(),
                         "Not all tasks have been executed. Most likely, a dead lock is reached.");
        }
    }
}
