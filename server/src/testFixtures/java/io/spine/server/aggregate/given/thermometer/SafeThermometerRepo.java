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

package io.spine.server.aggregate.given.thermometer;

import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.aggregate.given.thermometer.event.TemperatureChanged;
import io.spine.server.route.EventRouting;

import static io.spine.util.Preconditions2.checkNotDefaultArg;

/**
 * A {@link SafeThermometer thermometer} repository.
 */
public final class SafeThermometerRepo
        extends AggregateRepository<ThermometerId, SafeThermometer, Thermometer> {

    private final ThermometerId thermometer;

    /**
     * Creates a new repository for the {@code thermometer}.
     */
    public SafeThermometerRepo(ThermometerId thermometer) {
        this.thermometer = checkNotDefaultArg(thermometer);
    }

    @Override
    protected void setupEventRouting(EventRouting<ThermometerId> routing) {
        routing.unicast(TemperatureChanged.class, (e) -> thermometer);
    }
}
