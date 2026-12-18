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

package io.spine.test.client.users;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.client.users.event.UserLoggedIn;
import io.spine.test.client.users.event.UserLoggedOut;

import static io.spine.server.route.EventRoute.withId;

public final class ActiveUsersProjection
        extends Projection<ActiveUsersId, ActiveUsers, ActiveUsers.Builder> {

    public static final ActiveUsersId THE_ID = ActiveUsersId
            .newBuilder()
            .setValue("SingleInstance")
            .build();

    @Subscribe
    void on(UserLoggedIn event) {
        builder().setCount(builder().getCount() + 1);
    }

    @Subscribe
    void on(UserLoggedOut event) {
        builder().setCount(builder().getCount() - 1);
    }

    static final class Repository
            extends ProjectionRepository<ActiveUsersId, ActiveUsersProjection, ActiveUsers> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<ActiveUsersId> routing) {
            super.setupEventRouting(routing);
            routing.replaceDefault(
                    (message, context) -> withId(THE_ID)
            );
        }
    }
}
