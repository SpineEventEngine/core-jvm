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

package io.spine.server.trace.given.airport;

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.test.trace.AirportId;
import io.spine.test.trace.FlightCanceled;
import io.spine.test.trace.FlightId;
import io.spine.test.trace.FlightRescheduled;
import io.spine.test.trace.FlightScheduled;
import io.spine.test.trace.Timetable;
import io.spine.test.trace.Timetable.Schedule;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;
import static io.spine.util.Exceptions.newIllegalStateException;

final class TimetableProjection extends Projection<AirportId, Timetable, Timetable.Builder> {

    @Subscribe
    void on(FlightScheduled event) {
        var schedule = Schedule.newBuilder()
                .setFlight(event.getId())
                .setDestination(event.getTo()
                                     .getId())
                .setScheduledDeparture(event.getScheduledDeparture())
                .build();
        builder().addScheduledFlight(schedule);
    }

    @Subscribe
    void on(FlightRescheduled event) {
        var newDepartureTime = event.getScheduledDeparture();
        findFlight(event.getId())
                .setScheduledDeparture(newDepartureTime);
    }

    @Subscribe
    void on(FlightCanceled event) {
        List<Schedule> schedules = newArrayList(builder().getScheduledFlightList());
        schedules.removeIf(schedule -> schedule.getFlight().equals(event.getId()));
        builder().clearScheduledFlight()
                 .addAllScheduledFlight(schedules);
    }

    private Schedule.Builder findFlight(FlightId id) {
        var schedules = builder().getScheduledFlightBuilderList();
        var flight = schedules.stream()
                .filter(schedule -> schedule.getFlight()
                                            .equals(id))
                .findAny()
                .orElseThrow(() -> newIllegalStateException("Unknown flight %s.", id.getUuid()));
        return flight;
    }
}
