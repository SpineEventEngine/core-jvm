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

import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.given.thermometer.event.TemperatureChanged;
import io.spine.server.aggregate.given.thermometer.event.TermTemperatureChanged;
import io.spine.server.event.React;

import java.util.Optional;

/**
 * Ignores temperature changes outside its own range.
 */
public final class SafeThermometer extends Aggregate<ThermometerId, Thermometer, Thermometer.Builder> {

    private static final double MIN = 0;
    private static final double MAX = 120;

    @React
    Optional<TermTemperatureChanged> on(TemperatureChanged e) {
        var temperature = e.getFahrenheit();
        if (!withinBounds(temperature)) {
            return Optional.empty();
        }
        var change = TemperatureChange.newBuilder()
                .setNewValue(temperature)
                .setPreviousValue(state().getFahrenheit());
        var event = TermTemperatureChanged.newBuilder()
                .setThermometer(id())
                .setChange(change)
                .build();
        builder().setFahrenheit(event.getChange()
                                     .getNewValue());
        return Optional.of(event);
    }

    private static boolean withinBounds(double temperature) {
        return temperature > MIN && temperature < MAX;
    }
}
