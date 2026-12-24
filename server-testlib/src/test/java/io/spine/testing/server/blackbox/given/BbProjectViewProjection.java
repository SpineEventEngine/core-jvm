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

package io.spine.testing.server.blackbox.given;

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.BbProjectView;
import io.spine.testing.server.blackbox.event.BbProjectCreated;
import io.spine.testing.server.blackbox.event.BbProjectStarted;

import static io.spine.testing.server.blackbox.BbProject.Status.STARTED;

public final class BbProjectViewProjection
        extends Projection<BbProjectId, BbProjectView, BbProjectView.Builder> {

    BbProjectViewProjection(BbProjectId id) {
        super(id);
    }

    @Subscribe
    void on(BbProjectCreated event) {
        builder().setId(event.getProjectId());
    }

    @Subscribe
    void on(BbProjectStarted event) {
        builder().setStatus(STARTED);
    }
}
