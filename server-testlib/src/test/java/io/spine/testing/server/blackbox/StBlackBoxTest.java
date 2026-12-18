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

package io.spine.testing.server.blackbox;

import io.spine.server.BoundedContextBuilder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.core.given.GivenTenantId.generate;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Single-tenant `BlackBox` context should")
class StBlackBoxTest
        extends BlackBoxTest<StBlackBox> {

    @Override
    BoundedContextBuilder newBuilder() {
        return BoundedContextBuilder.assumingTests();
    }

    @Test
    @DisplayName("not allow setting a tenant ID")
    void prohibitTenantId() {
        assertThrows(IllegalStateException.class, () -> context().withTenant(generate()));
    }

    @Test
    @DisplayName("not allow creating `Client`s with a tenant ID")
    @SuppressWarnings("ResultOfMethodCallIgnored")  /* Expecting the exception. */
    void prohibitClientsWithTenant() {
        assertThrows(IllegalStateException.class,
                     () -> context().clients().create(generate()));
    }
}
