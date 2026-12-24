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

import com.google.protobuf.Descriptors.FieldDescriptor;
import com.google.protobuf.Timestamp;
import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;
import io.spine.validation.FieldAwareMessage;

/**
 * A mixin interface for the {@link Version} message type.
 */
@GeneratedMixin
public interface VersionMixin extends VersionOrBuilder, FieldAwareMessage, WithTime {

    /** Obtains the number part of the version. */
    default int number() {
        return getNumber();
    }

    @Override
    default Timestamp timestamp() {
        return getTimestamp();
    }

    /** Verifies if this version is zero. */
    default boolean isZero() {
        return number() == 0;
    }

    /** Checks if the version is an increment relative to the {@code other} version. */
    default boolean isIncrement(VersionOrBuilder other) {
        return number() > other.getNumber();
    }

    /** Checks if the version is an increment or at least equal to the {@code other} version. */
    default boolean isIncrementOrEqual(VersionOrBuilder other) {
        return number() >= other.getNumber();
    }

    /** Checks if the version is a decrement relative to the {@code other} version. */
    default boolean isDecrement(VersionOrBuilder other) {
        return number() < other.getNumber();
    }

    /** Checks if the version is a decrement or at least equal to the {@code other} version. */
    default boolean isDecrementOrEqual(VersionOrBuilder other) {
        return number() <= other.getNumber();
    }

    @Internal
    @Override
    default Object readValue(FieldDescriptor field) {
        return switch (field.getIndex()) {
            case 0 -> getNumber();
            case 1 -> getTimestamp();
            default -> getField(field);
        };
    }
}
