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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.Assertions.assertHasPrivateParameterlessCtor;
import static io.spine.testing.DisplayNames.HAVE_PARAMETERLESS_CTOR;
import static io.spine.testing.TestValues.nullRef;
import static io.spine.testing.core.given.GivenTenantId.nameOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`CurrentTenant` should")
class CurrentTenantTest {

    @Test
    @DisplayName(HAVE_PARAMETERLESS_CTOR)
    void haveUtilityConstructor() {
        assertHasPrivateParameterlessCtor(CurrentTenant.class);
    }

    @Test
    @DisplayName("reject null value")
    void rejectNullValue() {
        assertThrows(NullPointerException.class, () -> CurrentTenant.set(nullRef()));
    }

    @Test
    @DisplayName("reject default value")
    void rejectDefaultValue() {
        assertThrows(IllegalArgumentException.class,
                     () -> CurrentTenant.set(TenantId.getDefaultInstance()));
    }

    @Test
    @DisplayName("keep set value")
    void keepSetValue() {
        var expected = nameOf(getClass());

        CurrentTenant.set(expected);

        var currentTenant = CurrentTenant.get();
        assertTrue(currentTenant.isPresent());
        assertEquals(expected, currentTenant.get());
    }

    @Test
    @DisplayName("clear set value")
    void clearSetValue() {
        var value = nameOf(getClass());
        CurrentTenant.set(value);

        CurrentTenant.clear();

        assertFalse(CurrentTenant.get().isPresent());
    }
}
