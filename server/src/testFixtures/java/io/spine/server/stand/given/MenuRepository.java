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

package io.spine.server.stand.given;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.stand.DishAdded;
import io.spine.test.stand.DishRemoved;
import io.spine.test.stand.Menu;
import io.spine.test.stand.MenuId;

import static io.spine.server.route.EventRoute.withId;

public class MenuRepository extends ProjectionRepository<MenuId, MenuProjection, Menu> {

    @OverridingMethodsMustInvokeSuper
    @Override
    protected void setupEventRouting(EventRouting<MenuId> routing) {
        super.setupEventRouting(routing);
        routing.route(DishAdded.class, (message, context) -> withId(message.getId()))
               .route(DishRemoved.class, (message, context) -> withId(message.getId()));
    }
}
