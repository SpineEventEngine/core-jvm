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

package io.spine.server.model;

import io.spine.server.event.model.SubscriberSignature;
import io.spine.server.model.given.map.ARejectionSubscriber;
import io.spine.server.model.given.map.FilteredSubscription;
import io.spine.server.model.given.map.Int32ImportedTypedSubscriber;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.model.ReceptorScan.findMethodsBy;

@DisplayName("`MethodScan` should")
class ReceptorScanTest {

    @Test
    @DisplayName("provide a map with filter-less keys")
    void noFiltersInKeys() {
        var map = findMethodsBy(FilteredSubscription.class, new SubscriberSignature());
        assertThat(map)
                .hasSize(2);
        for (var key : map.keySet()) {
            assertThat(key)
                    .isEqualTo(key.withoutFilter());
        }
    }

    @Test
    @DisplayName("allow multiple subscriptions to the same rejection with different causes")
    void multipleRejectionSubscriptions() {
        var map = findMethodsBy(ARejectionSubscriber.class, new SubscriberSignature());
        assertThat(map.keys())
                .hasSize(2);
    }

    @Test
    @DisplayName("not include bridge methods")
    void bridgeMethods() {
        var map =
                findMethodsBy(Int32ImportedTypedSubscriber.class, new SubscriberSignature());
        assertThat(map.keys())
                .hasSize(1);
    }
}
