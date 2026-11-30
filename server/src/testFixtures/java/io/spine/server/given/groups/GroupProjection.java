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

package io.spine.server.given.groups;

import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.given.organizations.Organization;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.StateUpdateRouting;

import static io.spine.server.route.EventRoute.withId;

public final class GroupProjection extends Projection<GroupId, Group, Group.Builder> {

    @Subscribe /* `Organization` belongs to another Context called `Organizations`. */
    void on(Organization organization, EventContext systemContext) {
        var updateTime = systemContext.getTimestamp();
        builder().setId(id())
                 .setName(organization.getName() + updateTime)
                 .addAllParticipant(organization.getMemberList())
                 .addParticipant(organization.getHead());
    }

    public static final class Repository
            extends ProjectionRepository<GroupId, GroupProjection, Group> {

        @Override
        protected void setupStateRouting(StateUpdateRouting<GroupId> routing) {
            routing.route(Organization.class, (org, eventContext) ->
                    withId(GroupId.newBuilder()
                                   .setUuid(org.getHead().getValue())
                                   .build())
            );
        }
    }
}
