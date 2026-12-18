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

package io.spine.server.bus.given.stock;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRoute;
import io.spine.server.route.EventRouting;
import io.spine.test.bus.IndexName;
import io.spine.test.bus.JowDons;
import io.spine.test.bus.PriceDropped;
import io.spine.test.bus.PriceRaised;

import static java.lang.Math.round;

public final class JowDonsIndex extends Projection<IndexName, JowDons, JowDons.Builder> {

    public static final IndexName JOW_DONS = IndexName
            .newBuilder()
            .setName("Jow Dons")
            .build();

    @Subscribe
    void on(PriceRaised event) {
        ensureName();
        builder().setPoints(builder().getPoints() + round(event.getPercent()));
    }

    @Subscribe
    void on(PriceDropped event) {
        ensureName();
        builder().setPoints(builder().getPoints() - round(event.getPercent()));
    }

    private void ensureName() {
        builder().setName(id());
    }

    public static final class Repository
            extends ProjectionRepository<IndexName, JowDonsIndex, JowDons> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<IndexName> routing) {
            super.setupEventRouting(routing);
            routing.replaceDefault((event, context) -> EventRoute.withId(JOW_DONS));
        }
    }
}
