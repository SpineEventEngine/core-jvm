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

import com.google.protobuf.Timestamp;
import io.spine.base.Time;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`TenantAwareFunction0` should")
class TenantAwareFunction0Test {

    @Test
    @DisplayName("require current tenant set")
    void requireCurrentTenantSet() {
        assertThrows(IllegalStateException.class,
                     () -> new TenantAwareFunction0<Timestamp>() {
                         @Override
                         public Timestamp apply() {
                             return Time.currentTime();
                         }
                     });
    }
}
