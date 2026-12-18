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

import io.spine.annotation.SPI;
import io.spine.core.TenantId;

/**
 * An abstract base for operations on a tenant data.
 *
 * @see #execute()
 */
@SPI
public abstract class TenantAwareOperation extends TenantAware implements Runnable {

    /**
     * Creates an instance of an operation that uses the {@code TenantId}
     * set in the execution context.
     *
     * @throws IllegalStateException if there is no current {@code TenantId} set
     */
    protected TenantAwareOperation() throws IllegalStateException {
        super();
    }

    /**
     * Creates an instance of an operation for the tenant specified by the passed ID.
     *
     * <p>If a default instance of {@link TenantId} is passed (because the application works in
     * a single-tenant mode), {@linkplain SingleTenantIndex#tenantId() singleTenant()} value will be
     * substituted.
     *
     * @param tenantId the tenant ID or {@linkplain TenantId#getDefaultInstance() default value}
     */
    protected TenantAwareOperation(TenantId tenantId) {
        super(tenantId);
    }

    /**
     * Executes the operation.
     *
     * <p>The execution goes through the following steps:
     * <ol>
     *     <li>The current tenant ID is obtained and remembered.
     *     <li>The tenant ID passed to the constructor is set as current.
     *     <li>The {@link #run()} method is called.
     *     <li>The previous tenant ID is set as current.
     * </ol>
     */
    public void execute() {
        var remembered = CurrentTenant.get();
        try {
            CurrentTenant.set(tenantId());
            run();
        } finally {
            if (remembered.isPresent()) {
                CurrentTenant.set(remembered.get());
            } else {
                CurrentTenant.clear();
            }
        }
    }
}
