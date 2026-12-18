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

import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Duration;
import com.google.protobuf.util.Durations;
import io.spine.base.Time;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.testing.NullPointerTester.Visibility.PACKAGE;
import static com.google.common.truth.Truth.assertThat;
import static com.google.protobuf.util.Timestamps.subtract;
import static com.google.protobuf.util.Timestamps.toMillis;

@DisplayName("`Turbulence` should")
class TurbulenceTest {

    @Test
    @DisplayName("not accept `null` values of `Duration` at creation")
    void notAcceptNulls() {
        new NullPointerTester().setDefault(Duration.class, Duration.getDefaultInstance())
                               .testStaticMethods(Turbulence.class, PACKAGE);
    }

    @Test
    @DisplayName("define the turbulence start time " +
            "by counting back its duration from the current time")
    void defineStartTime() {
        var duration = Durations.fromSeconds(10);
        var turbulence = Turbulence.of(duration);
        var actual = turbulence.whenStarts();

        var currentTime = Time.currentTime();
        var approximateExpected = subtract(currentTime, duration);

        var difference = Math.abs(toMillis(actual) - toMillis(approximateExpected));
        assertThat(difference).isLessThan(50 /* ms */);
    }
}
