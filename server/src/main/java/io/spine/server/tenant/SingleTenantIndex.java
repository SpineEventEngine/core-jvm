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

package io.spine.server.tenant;

import com.google.common.collect.ImmutableSet;
import io.spine.core.TenantId;

import java.util.Set;

/**
 * A null-object implementation of {@code TenantIndex} for use in a single-tenant
 * execution context.
 */
@SuppressWarnings("ImmutableEnumChecker") /* This enum implements the Singleton pattern here,
   and the mutable `closed` field is its state. */
enum SingleTenantIndex implements TenantIndex {

    INSTANCE;

    /**
     * A stub instance of {@code TenantId} to be used by the storage in single-tenant context.
     */
    private static final TenantId singleTenant =
            TenantId.newBuilder()
                    .setValue("SINGLE_TENANT")
                    .build();

    private static final ImmutableSet<TenantId> index = ImmutableSet.of(singleTenant);

    private volatile boolean closed = false;

    /**
     * Returns a constant for single-tenant applications.
     */
    static TenantId tenantId() {
        return singleTenant;
    }

    @Override
    public void keep(TenantId id) {
        // Do nothing.
    }

    @Override
    public Set<TenantId> all() {
        return index;
    }

    @Override
    public boolean isOpen() {
        return !closed;
    }

    @Override
    public void close() {
        closed = true;
    }
}
