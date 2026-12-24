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

package io.spine.testing.server.entity;

import com.google.common.truth.FailureMetadata;
import com.google.common.truth.Subject;
import com.google.common.truth.extensions.proto.ProtoSubject;
import io.spine.annotation.VisibleForTesting;
import io.spine.core.Version;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.truth.Truth.assertAbout;

/**
 * A set of checks for the {@link io.spine.server.entity.Entity Entity} version.
 */
@VisibleForTesting
public final class EntityVersionSubject extends ProtoSubject {

    private final @Nullable Version actual;

    private EntityVersionSubject(FailureMetadata failureMetadata, @Nullable Version message) {
        super(failureMetadata, message);
        this.actual = message;
    }

    public static EntityVersionSubject assertEntityVersion(Version version) {
        return assertAbout(entityVersion()).that(version);
    }

    /**
     * Verifies the version is an increment of the {@code other}.
     */
    public void isNewerThan(Version other) {
        checkNotNull(other);
        if (actual() == null) {
            isNotNull();
        } else {
            check("isIncrement()").that(nonNullActual().isIncrement(other))
                                  .isTrue();
        }
    }

    /**
     * Verifies the version is an increment or at least equal to the {@code other}.
     */
    public void isNewerOrEqualTo(Version other) {
        checkNotNull(other);
        if (actual() == null) {
            isNotNull();
        } else {
            check("isIncrementOrEqual()").that(nonNullActual().isIncrementOrEqual(other))
                                         .isTrue();
        }
    }

    /**
     * Verifies the version is a decrement of the {@code other}.
     */
    public void isOlderThan(Version other) {
        checkNotNull(other);
        if (actual() == null) {
            isNotNull();
        } else {
            check("isDecrement()").that(nonNullActual().isDecrement(other))
                                  .isTrue();
        }
    }

    /**
     * Verifies the version is a decrement or at least equal to the {@code other}.
     */
    public void isOlderOrEqualTo(Version other) {
        checkNotNull(other);
        if (actual() == null) {
            isNotNull();
        } else {
            check("isDecrementOrEqual()").that(nonNullActual().isDecrementOrEqual(other))
                                         .isTrue();
        }
    }

    /**
     * Obtains the entity version under verification.
     */
    public @Nullable Version actual() {
        return actual;
    }

    private Version nonNullActual() {
        assertExists();
        return checkNotNull(actual);
    }

    private void assertExists() {
        isNotNull();
    }

    static
    Subject.Factory<EntityVersionSubject, Version> entityVersion() {
        return EntityVersionSubject::new;
    }
}
