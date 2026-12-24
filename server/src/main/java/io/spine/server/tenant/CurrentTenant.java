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

import io.spine.core.TenantId;

import java.util.Optional;

import static io.spine.util.Preconditions2.checkNotDefaultArg;

/**
 * This class allows obtaining an ID of the current tenant when handling
 * a command or a query in a multi-tenant application.
 *
 * @see <a href="http://ramblingsofraju.com/wp-content/uploads/2016/08/Multi-Tenant-Data-Architecture.pdf">Multi-Tenant Data Architecture</a>
 */
final class CurrentTenant {

    private static final ThreadLocal<TenantId> threadLocal = new ThreadLocal<>();

    /** Prevent instantiation of this utility class. */
    private CurrentTenant() {
    }

    /**
     * Obtains the ID of a tenant served in the current thread.
     *
     * @return ID of the tenant or {@linkplain Optional#empty() empty Optional} if
     *         the current thread works not in a multi-tenant context
     */
    static Optional<TenantId> get() {
        var result = threadLocal.get();
        return Optional.ofNullable(result);
    }

    /**
     * Ensures that there is {@code TenantId} set for the current execution context.
     *
     * <p>If this is not the case, {@code IllegalStateException} will be thrown.
     *
     * @return the ID of the current tenant
     * @throws IllegalStateException if there is no current tenant ID set
     */
    static TenantId ensure() throws IllegalStateException {
        var currentTenant = get();
        if (currentTenant.isEmpty()) {
            throw new IllegalStateException(
                    "No current `TenantId` set in multi-tenant execution context.");
        }
        return currentTenant.get();
    }

    /**
     * Sets the ID of the tenant served in the current thread.
     *
     * @param tenantId a non-null and non-default instance of {@code TenantId}
     */
    static void set(TenantId tenantId) {
        checkNotDefaultArg(tenantId, "A tenant ID must not be a default value.");
        threadLocal.set(tenantId);
    }

    /**
     * Clears the stored value.
     */
    static void clear() {
        threadLocal.set(null);
    }
}
