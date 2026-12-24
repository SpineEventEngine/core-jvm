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

package io.spine.core;

import com.google.protobuf.Timestamp;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.base.Time.currentTime;
import static java.lang.String.format;

/**
 * Utilities for working with {@link Version}.
 */
public final class Versions {

    /** Prevent instantiation of this utility class. */
    private Versions() {
    }

    private static Version create(int number, Timestamp timestamp) {
        return Version.newBuilder()
                      .setNumber(number)
                      .setTimestamp(timestamp)
                      .build();
    }

    /**
     * Creates a new instance with the zero number and current system time.
     */
    public static Version zero() {
        return create(0, currentTime());
    }

    /**
     * Creates a new instance with the passed number and the timestamp.
     */
    public static Version newVersion(int number, Timestamp timestamp) {
        checkNotNull(timestamp);
        return create(number, timestamp);
    }

    /**
     * Creates a new {@code Version} with the number increased by one
     * and the timestamp of the current system time.
     */
    public static Version increment(Version version) {
        checkNotNull(version);
        var result = create(version.getNumber() + 1, currentTime());
        return result;
    }

    /**
     * Ensures that an entity transits into a new version with a greater number.
     *
     * @param currentVersion the current version of an entity
     * @param newVersion the candidate for the new version of the entity
     * @throws IllegalArgumentException if {@code newVersion} has a number less than or equal
     *                                  to that of {@code currentVersion}
     */
    public static void checkIsIncrement(Version currentVersion, Version newVersion) {
        checkNotNull(currentVersion);
        checkNotNull(newVersion);
        if (!newVersion.isIncrement(currentVersion)) {
            var errMsg = format(
                    "New version number (%d) cannot be less than or equal to the current (%d).",
                    newVersion.getNumber(), currentVersion.getNumber());
            throw new IllegalArgumentException(errMsg);
        }
    }
}
