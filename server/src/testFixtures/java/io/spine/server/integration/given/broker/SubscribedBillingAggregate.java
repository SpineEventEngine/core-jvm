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

package io.spine.server.integration.given.broker;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.event.React;
import io.spine.server.integration.broker.BillingAgg;
import io.spine.server.integration.broker.CreditsHeld;
import io.spine.server.integration.broker.PhotosUploaded;

final class SubscribedBillingAggregate extends Aggregate<String, BillingAgg, BillingAgg.Builder> {

    @React
    CreditsHeld on(PhotosUploaded event) {
        var creditsHeld = CreditsHeld.generate();
        builder().setId(creditsHeld.getUuid());
        return creditsHeld;
    }
}
