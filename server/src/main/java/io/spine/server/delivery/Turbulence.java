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

import com.google.protobuf.Duration;
import com.google.protobuf.Timestamp;
import io.spine.base.Time;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.protobuf.util.Timestamps.subtract;

/**
 * Defines the turbulence period in a catch-up delivery.
 *
 * <p>Turbulence is a period in time, when the stream of historical events is mixed with
 * the stream of live events at the very end of the catch-up process.
 *
 * <p>It starts when the catch-up comes close to the current time in the event history.
 * In this phase the task is to understand when to stop reading the history and switch back
 * to delivering the live events dispatched to the catching-up projections.
 */
final class Turbulence {

    private final Duration duration;

    private Turbulence(Duration duration) {
        this.duration = duration;
    }

    /**
     * Creates a new instance of {@code Turbulence} with the specified duration.
     */
    static Turbulence of(Duration duration) {
        checkNotNull(duration);
        return new Turbulence(duration);
    }

    /**
     * Returns the start time of the turbulence period, counting back from the
     * {@linkplain Time#currentTime() current time}.
     */
    Timestamp whenStarts() {
        return subtract(Time.currentTime(), duration);
    }
}
