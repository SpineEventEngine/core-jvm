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
import io.spine.time.java.JavaTimeExtensions;
import io.spine.time.TimestampExtensions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * An object with associated point in time.
 */
public interface WithTime {

    /**
     * Obtains the point in time associated with the object.
     */
    Timestamp timestamp();

    /**
     * Verifies if associated time is after the passed point in time.
     */
    default boolean isAfter(Timestamp other) {
        checkNotNull(other);
        return TimestampExtensions.isAfter(timestamp(), other);
    }

    /**
     * Verifies if the associated time is before the passed point in time.
     */
    default boolean isBefore(Timestamp other) {
        checkNotNull(other);
        return TimestampExtensions.isBefore(timestamp(), other);
    }

    /**
     * Verifies if the associated time point is within the passed period of time.
     *
     * @param periodStart
     *         lower bound, exclusive
     * @param periodEnd
     *         higher bound, inclusive
     * @return {@code true} if the time point of the command creation lies in between the given
     *         two bounds
     */
    default boolean isBetween(Timestamp periodStart, Timestamp periodEnd) {
        checkNotNull(periodStart);
        checkNotNull(periodEnd);
        return TimestampExtensions.isBetween(timestamp(), periodStart, periodEnd);
    }

    /**
     * Obtains the associated time point as {@link Instant}.
     *
     * @see #timestamp()
     */
    default Instant instant() {
        return JavaTimeExtensions.toInstant(timestamp());
    }

    /**
     * Obtains the local date of the {@linkplain #instant() associated time point}.
     */
    default LocalDate localDate() {
        @SuppressWarnings("FromTemporalAccessor") // `Instant` does have date info.
        var result = LocalDate.from(instant());
        return result;
    }

    /**
     * Obtains the local date and time of the {@linkplain #instant() associated time point}.
     */
    default LocalDateTime localDateTime() {
        @SuppressWarnings("FromTemporalAccessor") // `Instant` does have date/time info.
        var result = LocalDateTime.from(instant());
        return result;
    }
}
