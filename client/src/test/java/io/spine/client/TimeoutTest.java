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

package io.spine.client;

import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static com.google.common.truth.Truth.assertThat;

@DisplayName("`Timeout` should")
class TimeoutTest {

    @Test
    @DisplayName("reject nulls")
    void nullCheck() {
        new NullPointerTester().testAllPublicStaticMethods(Timeout.class);
    }

    @Test
    @DisplayName("obtain value and unit")
    void valueAndUnit() {
        var value = 356;
        var unit = TimeUnit.DAYS;

        var timeout = Timeout.of(value, unit);
        assertThat(timeout.value())
                .isEqualTo(value);
        assertThat(timeout.unit())
                .isEqualTo(unit);
    }

    @Test
    @DisplayName("have `hashCode()` and `equals()`")
    void hashCodeAndEquals() {
        new EqualsTester()
                .addEqualityGroup(Timeout.of(5, TimeUnit.MINUTES))
                .addEqualityGroup(Timeout.of(100, TimeUnit.MILLISECONDS),
                                  Timeout.of(100, TimeUnit.MILLISECONDS))
                .addEqualityGroup(Timeout.of(0, TimeUnit.NANOSECONDS))
                .testEquals();
    }

    @Test
    @DisplayName("have string diagnostics output")
    void diags() {
        var timout = 100;
        var unit = TimeUnit.HOURS;
        var diags = Timeout.of(timout, unit)
                           .toString();

        var assertOutput = assertThat(diags);
        assertOutput.contains(String.valueOf(timout));
        assertOutput.contains(String.valueOf(unit));
    }
}
