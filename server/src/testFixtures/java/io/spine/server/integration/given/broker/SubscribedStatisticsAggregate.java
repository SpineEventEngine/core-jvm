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
import io.spine.server.integration.broker.PhotosUploaded;
import io.spine.server.integration.broker.StatisticsAgg;
import io.spine.server.integration.broker.TotalPhotosUploadedIncreased;

final class SubscribedStatisticsAggregate extends Aggregate<String, StatisticsAgg, StatisticsAgg.Builder> {

    @React
    TotalPhotosUploadedIncreased on(PhotosUploaded event) {
        var increased = TotalPhotosUploadedIncreased.generate();
        builder().setId(increased.getUuid());
        return increased;
    }
}
