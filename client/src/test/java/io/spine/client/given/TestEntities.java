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

package io.spine.client.given;

import io.spine.test.client.TestEntityId;

import static java.util.concurrent.ThreadLocalRandom.current;

/**
 * A set of utilities working with test entities.
 */
public final class TestEntities {

    /**
     * Prevents the utility class instantiation.
     */
    private TestEntities() {
    }

    /**
     * Creates a new random {@code TestEntityId}.
     *
     * <p>The numeric value of the ID is between {@code 1} (inclusive)
     * and {@code 100_000_000} (exclusive).
     *
     * @return new random ID
     */
    public static TestEntityId randomId() {
        var randomNumber = current().nextInt(1, 100_000_000);
        return TestEntityId.newBuilder()
                .setValue(randomNumber)
                .build();
    }
}
