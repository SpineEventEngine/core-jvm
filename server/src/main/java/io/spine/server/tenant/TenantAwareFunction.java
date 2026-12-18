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

import java.util.function.Function;

/**
 * A function that is calculated in a tenant context.
 *
 * @param <F>
 *         the type of the input
 * @param <T>
 *         the type of the output
 */
@SPI
public abstract class TenantAwareFunction<F, T> extends TenantAware implements Function<F, T> {

    protected TenantAwareFunction() throws IllegalStateException {
        super();
    }

    protected TenantAwareFunction(TenantId tenantId) {
        super(tenantId);
    }

    /**
     * Returns the result of {@linkplain #apply(Object) applying} the function to the passed
     * {@code input}.
     *
     * <p>The execution goes through the following steps:
     * <ol>
     *     <li>The current tenant ID is obtained and remembered.
     *     <li>The tenant ID passed to the constructor is set as current.
     *     <li>The {@link #apply(Object)} method is called.
     *     <li>The previous tenant ID is set as current.
     * </ol>
     */
    public T execute(F input) {
        T result;
        var remembered = CurrentTenant.get();
        try {
            CurrentTenant.set(tenantId());
            result = apply(input);
            return result;
        } finally {
            if (remembered.isPresent()) {
                CurrentTenant.set(remembered.get());
            } else {
                CurrentTenant.clear();
            }
        }
    }
}
