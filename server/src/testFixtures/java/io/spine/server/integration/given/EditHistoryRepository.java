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

package io.spine.server.integration.given;

import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.server.integration.DocumentId;
import io.spine.server.integration.EditHistory;
import io.spine.server.integration.TextEdited;
import io.spine.server.integration.UserDeleted;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;

import static io.spine.server.route.EventRoute.withId;

public class EditHistoryRepository
        extends ProjectionRepository<DocumentId, EditHistoryProjection, EditHistory> {

    @OverridingMethodsMustInvokeSuper
    @Override
    protected void setupEventRouting(EventRouting<DocumentId> routing) {
        super.setupEventRouting(routing);
        routing.route(TextEdited.class,
                      (message, context) -> withId(message.getId()));
        // Routing an event to all projections of a type is generally a bad idea.
        // However, it is good enough for the sake of testing.
        routing.route(UserDeleted.class,
                      (message, context) -> ImmutableSet.copyOf(storage().index()));
    }
}
