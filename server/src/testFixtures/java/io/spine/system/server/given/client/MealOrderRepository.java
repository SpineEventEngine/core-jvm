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

package io.spine.system.server.given.client;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.system.server.MealOrder;
import io.spine.test.system.server.OrderDelivered;
import io.spine.test.system.server.OrderId;
import io.spine.test.system.server.OrderPlaced;

import static io.spine.server.route.EventRoute.withId;

public final class MealOrderRepository
        extends ProjectionRepository<OrderId, MealOrderProjection, MealOrder> {

    @OverridingMethodsMustInvokeSuper
    @Override
    protected void setupEventRouting(EventRouting<OrderId> routing) {
        super.setupEventRouting(routing);
        routing.route(OrderPlaced.class, (message, context) -> withId(message.getId()))
               .route(OrderDelivered.class, (message, context) -> withId(message.getId()));
    }
}
