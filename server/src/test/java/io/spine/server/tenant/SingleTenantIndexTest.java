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

import com.google.common.collect.ImmutableList;
import io.spine.core.TenantId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.TestValues.randomString;

@DisplayName("`SingleTenantIndex` should")
class SingleTenantIndexTest {

    private final TenantIndex index = TenantIndex.singleTenant();

    @Test
    @DisplayName("not add passed IDs")
    void keep() {
        List<TenantId> before = ImmutableList.copyOf(index.all());
        index.keep(TenantId.newBuilder()
                           .setValue(randomString())
                           .build());
        List<TenantId> after = ImmutableList.copyOf(index.all());
        assertThat(after).isEqualTo(before);
    }

    @Test
    @DisplayName("return set with one element")
    void getAll() {
        List<TenantId> items = ImmutableList.copyOf(index.all());

        assertThat(items).containsExactly(SingleTenantIndex.tenantId());
    }
}
