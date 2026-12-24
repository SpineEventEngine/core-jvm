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

import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.core.TenantId;
import io.spine.security.InvocationGuard;

/**
 * Support utility for tenant-aware tests.
 *
 * @apiNote This class is only for internal use by the Testutil Server library.
 *         Calling its methods from other code would result in run-time exceptions.
 */
@Internal
@VisibleForTesting
public final class TenantAwareTestSupport {

    private static final String CALLER_CLASS = "io.spine.testing.server.tenant.TenantAwareTest";

    /** Prevents instantiation of this utility class. */
    private TenantAwareTestSupport() {
    }

    /** Sets the current tenant. */
    public static void inject(TenantId tenantId) throws SecurityException  {
        InvocationGuard.allowOnly(CALLER_CLASS);
        CurrentTenant.set(tenantId);
    }

    /** Clears the current tenant. */
    public static void clear() throws SecurityException {
        InvocationGuard.allowOnly(CALLER_CLASS);
        CurrentTenant.clear();
    }
}
