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
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.util.Durations;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static com.google.common.truth.Truth.assertThat;
import static com.google.common.util.concurrent.Uninterruptibles.sleepUninterruptibly;
import static io.spine.server.delivery.DeliveryStrategy.newIndex;
import static io.spine.server.delivery.given.DeliveryTestEnv.generateNodeId;
import static java.time.Duration.ofMillis;
import static java.time.Duration.ofSeconds;
import static java.util.stream.IntStream.range;

/**
 * An abstract base for {@link ShardedWorkRegistry} tests.
 */
@DisplayName("`ShardedWorkRegistry` should")
public abstract class ShardedWorkRegistryTest {

    /**
     * Creates a new instance of {@code ShardedWorkRegistry}.
     */
    protected abstract ShardedWorkRegistry registry();

    @Test
    @DisplayName("pick up the shard if it is not picked up previously, and allow to complete it")
    void testPickUp() {
        var registry = registry();

        var index = newIndex(1, 42);
        var node = generateNodeId();

        var outcome = registry.pickUp(index, node);
        var session = assertSession(outcome, index);

        assertAlreadyPicked(registry.pickUp(index, node), session.getWorker());
        assertAlreadyPicked(registry.pickUp(index, generateNodeId()), session.getWorker());

        registry.release(session);
        var newOutcome = registry.pickUp(index, generateNodeId());
        assertSession(newOutcome, index);
    }

    @Test
    @DisplayName("release the shards which sessions expired")
    void testReleaseExpired() {
        var registry = registry();

        var totalShards = 35;

        var indexes = pickUp(registry, totalShards, totalShards);
        var releasedIndexes =
                registry.releaseExpiredSessions(Durations.fromSeconds(100));
        assertThat(releasedIndexes.iterator()
                                  .hasNext()).isFalse();

        sleepUninterruptibly(ofMillis(101));
        releasedIndexes = registry.releaseExpiredSessions(Durations.fromMillis(100));
        assertThat(releasedIndexes).containsExactlyElementsIn(indexes);

        for (var shardIndex : indexes) {
            var anotherNode = generateNodeId();
            var outcome = registry.pickUp(shardIndex, anotherNode);
            assertSession(outcome, shardIndex);
        }
    }

    @Test
    @DisplayName("release a shard only if it's blocked")
    void testOnlyReleaseBlocked() {
        var registry = registry();

        var totalShards = 12;

        var expirationPeriod = Durations.fromMillis(1);
        pickUp(registry, totalShards, totalShards);
        sleepUninterruptibly(ofSeconds(1));
        registry.releaseExpiredSessions(expirationPeriod);

        // Pick up half of the shards and leave another half empty.
        var newIndexes = pickUp(registry, totalShards, totalShards / 2);
        sleepUninterruptibly(ofSeconds(1));
        var releasedIndexes = registry.releaseExpiredSessions(expirationPeriod);
        assertThat(releasedIndexes).containsExactlyElementsIn(newIndexes);
    }

    private static ImmutableSet<ShardIndex>
    pickUp(ShardedWorkRegistry registry, int outOfTotal, int howMany) {
        var indexes = range(1, howMany)
                .mapToObj(i -> {
                    var newNode = generateNodeId();
                    var newIndex = newIndex(i, outOfTotal);

                    var outcome = registry.pickUp(newIndex, newNode);
                    assertSession(outcome, newIndex);
                    return newIndex;
                })
                .collect(toImmutableSet());
        return indexes;
    }

    /**
     * Asserts that the given {@code outcome} indicates a successfully picked up shard with
     * the given {@code index}.
     */
    @CanIgnoreReturnValue
    private static ShardSessionRecord assertSession(PickUpOutcome outcome, ShardIndex index) {
        assertThat(outcome.session()).isPresent();
        var actualSession = outcome.getSession();
        assertThat(actualSession.getIndex()).isEqualTo(index);
        return actualSession;
    }

    /**
     * Asserts that the given {@code outcome} indicates that shard
     * is already picked up by the given {@code expected} worker.
     *
     * @return the {@code WorkerId} from the {@code outcome}
     */
    @CanIgnoreReturnValue
    private static ShardAlreadyPickedUp
    assertAlreadyPicked(PickUpOutcome outcome, WorkerId expected) {
        assertThat(outcome.alreadyPicked()).isPresent();
        assertThat(outcome.getAlreadyPicked()
                          .getWorker()).isEqualTo(expected);
        return outcome.getAlreadyPicked();
    }
}
