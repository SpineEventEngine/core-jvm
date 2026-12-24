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

package io.spine.server.delivery.given;

import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;
import io.spine.server.procman.ProcessManagerRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.delivery.DTaskAssigned;
import io.spine.test.delivery.DTaskAssignment;
import io.spine.test.delivery.DTaskCreated;
import io.spine.testing.core.given.GivenUserId;

public class TaskAssignment
        extends ProcessManager<String, DTaskAssignment, DTaskAssignment.Builder> {

    @React
    DTaskAssigned on(DTaskCreated event) {
        var rawId = event.getId();
        builder().setId(rawId);
        return DTaskAssigned.newBuilder()
                .setId(rawId)
                .setAssignee(GivenUserId.generated())
                .build();
    }

    public static class Repository
            extends ProcessManagerRepository<String, TaskAssignment, DTaskAssignment> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<String> routing) {
            super.setupEventRouting(routing);
            routing.route(DTaskCreated.class,
                          (message, context) -> ImmutableSet.of(message.getId()));
        }
    }
}
