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

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.delivery.DCounter;
import io.spine.test.delivery.NumberAdded;
import io.spine.type.TypeName;

/**
 * Counts the incoming events.
 *
 * <p>Allows to configure the weight of the event. I.e. if the multiplier is {@code 3}, then
 * each incoming event will increase the counter value by {@code 3}.
 *
 * <p>By default, the weight is {@code 1}.
 */
public final class CounterView extends Projection<String, DCounter, DCounter.Builder> {

    private static int weight = 1;

    public static void changeWeightTo(int value) {
        weight = value;
    }

    @Subscribe
    @SuppressWarnings("unused")
    void on(NumberAdded event, EventContext context) {
        var builder = builder();
        builder.setTotal(builder.getTotal() + weight);
    }

    public static TypeName projectionType() {
        return TypeName.of(DCounter.class);
    }

    public static final class Repository
            extends ProjectionRepository<String, CounterView, DCounter> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<String> routing) {
            super.setupEventRouting(routing);
            routing.unicast(NumberAdded.class, NumberAdded::getCalculatorId);
        }
    }
}
