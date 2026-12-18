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

package io.spine.testing.server.entity.given;

import com.google.protobuf.Duration;
import com.google.protobuf.util.Durations;
import io.spine.core.Version;

import static com.google.protobuf.util.Timestamps.add;
import static com.google.protobuf.util.Timestamps.subtract;
import static io.spine.base.Time.currentTime;

public final class GivenEntityVersion {

    private static final Duration TEN_DAYS = Durations.fromDays(10);

    /** Prevents instantiation of this test env class. */
    private GivenEntityVersion() {
    }

    public static Version version() {
        var version = Version.newBuilder()
                .setNumber(42)
                .setTimestamp(currentTime())
                .build();
        return version;
    }

    public static Version olderVersion() {
        var version = Version.newBuilder()
                .setNumber(15)
                .setTimestamp(subtract(currentTime(), TEN_DAYS))
                .build();
        return version;
    }

    public static Version newerVersion() {
        var version = Version.newBuilder()
                .setNumber(125)
                .setTimestamp(add(currentTime(), TEN_DAYS))
                .build();
        return version;
    }
}
