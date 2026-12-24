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

import javax.annotation.concurrent.ThreadSafe;

/**
 * A counter providing the version for the incoming {@code InboxMessage}s.
 *
 * <p>Serves to distinguish the messages arrived at the very same millisecond, even from
 * different threads.
 *
 * <p>Hard-coded to reset the value to zero every {@link #MAX_VERSION} times. This allows
 * avoiding any number overflows, but still is sufficient for realistic use-cases.
 */
@ThreadSafe
final class VersionCounter {

    private static final int MAX_VERSION = 10_000;
    private static final VersionCounter instance = new VersionCounter();

    private int counter;

    private synchronized int getNextValue() {
        counter++;
        counter = counter % MAX_VERSION;
        return counter;
    }

    /**
     * Obtains the next version value.
     */
    static int next() {
        return instance.getNextValue();
    }
}
