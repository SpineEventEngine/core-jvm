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

package io.spine.testing.core.given;

import io.spine.base.Identifier;
import io.spine.core.TenantId;

import static io.spine.util.Preconditions2.checkNotEmptyOrBlank;

/**
 * Collection of factory methods for creating identifiers for tests.
 */
public final class GivenTenantId {

    /**
     * The prefix for generated tenant identifiers.
     */
    private static final String TENANT_PREFIX = "tenant-";

    /** Prevent instantiation of this utility class. */
    private GivenTenantId() {
    }

    /**
     * Generates a new UUID-based {@code TenantId}.
     */
    public static TenantId generate() {
        return of(TENANT_PREFIX + Identifier.newUuid());
    }

    /**
     * Creates a new {@code TenantId} with the passed value.
     *
     * @param value must be non-null, not empty, and not-blank
     * @return new {@code TenantId}
     */
    public static TenantId of(String value) {
        checkNotEmptyOrBlank(value, "A tenant ID cannot be empty or blank.");
        return TenantId.newBuilder()
                       .setValue(value)
                       .build();
    }

    /**
     * Creates a test instance of {@code TenantId} with the simple name of the passed test class.
     */
    public static TenantId nameOf(Class<?> testClass) {
        return of(testClass.getSimpleName());
    }
}
