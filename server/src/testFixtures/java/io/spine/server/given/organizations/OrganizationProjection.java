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

package io.spine.server.given.organizations;

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;

public final class OrganizationProjection
        extends Projection<OrganizationId, Organization, Organization.Builder> {

    private OrganizationProjection(OrganizationId id) {
        super(id);
    }

    @Subscribe
    void on(OrganizationEstablished event) {
        builder().setId(event.getId())
                 .setName(event.getName())
                 .setHead(event.getHead());
    }

    public static final class Repository
            extends ProjectionRepository<OrganizationId, OrganizationProjection, Organization> {
    }
}
