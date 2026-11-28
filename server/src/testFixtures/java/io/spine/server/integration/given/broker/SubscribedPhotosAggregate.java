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
import io.spine.server.command.Assign;
import io.spine.server.event.React;
import io.spine.server.integration.broker.CreditsHeld;
import io.spine.server.integration.broker.PhotosAgg;
import io.spine.server.integration.broker.PhotosProcessed;
import io.spine.server.integration.broker.PhotosUploaded;
import io.spine.server.integration.broker.UploadPhotos;

final class SubscribedPhotosAggregate extends Aggregate<String, PhotosAgg, PhotosAgg.Builder> {

    @Assign
    PhotosUploaded handler(UploadPhotos command) {
        var event = PhotosUploaded.generate();
        builder().setId(event.getUuid());
        return event;
    }

    @React
    PhotosProcessed on(CreditsHeld event) {
        var processed = PhotosProcessed.generate();
        builder().setId(processed.getUuid());
        return processed;
    }
}
