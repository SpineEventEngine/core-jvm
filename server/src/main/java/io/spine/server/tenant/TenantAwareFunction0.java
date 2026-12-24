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

import com.google.protobuf.Empty;
import io.spine.annotation.SPI;
import io.spine.core.TenantId;
import org.jspecify.annotations.Nullable;

/**
 * A tenant-aware function that takes no parameters.
 *
 * @param <T> the type of the result returned by the function
 */
@SPI
public abstract class TenantAwareFunction0<T> extends TenantAwareFunction<Empty, T> {

    protected TenantAwareFunction0() throws IllegalStateException {
        super();
    }

    protected TenantAwareFunction0(TenantId tenantId) {
        super(tenantId);
    }

    public abstract T apply();

    @Override
    public @Nullable T apply(@Nullable Empty input) {
        return apply();
    }

    public T execute() {
        return execute(Empty.getDefaultInstance());
    }
}
