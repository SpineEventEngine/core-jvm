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

import io.spine.core.CommandContext;
import io.spine.server.command.Assign;
import io.spine.server.command.Command;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;
import io.spine.test.trace.Boarding;
import io.spine.test.trace.BoardingCanceled;
import io.spine.test.trace.BoardingCompleted;
import io.spine.test.trace.BoardingStarted;
import io.spine.test.trace.CancelBoarding;
import io.spine.test.trace.CompleteBoarding;
import io.spine.test.trace.FlightCanceled;
import io.spine.test.trace.FlightId;
import io.spine.test.trace.FlightScheduled;
import io.spine.time.Now;
import io.spine.time.ZonedDateTime;
import io.spine.time.ZonedDateTimes;

import java.time.Duration;

import static io.spine.test.trace.Boarding.Status.NOT_STARTED;
import static io.spine.test.trace.Boarding.Status.STARTED;
import static io.spine.time.ZonedDateTimes.toJavaTime;
import static java.time.temporal.ChronoUnit.HOURS;

final class BoardingProcman extends ProcessManager<FlightId, Boarding, Boarding.Builder> {

    @React
    BoardingStarted on(FlightScheduled event) {
        var scheduledDeparture = event.getScheduledDeparture();
        var twoHours = Duration.of(2, HOURS);
        var start = ZonedDateTimes.of(
                toJavaTime(scheduledDeparture).minus(twoHours)
        );
        builder().setFlight(event.getId())
                 .setScheduledStart(start)
                 .setScheduledEnd(scheduledDeparture)
                 .setStatus(NOT_STARTED);
        return BoardingStarted.newBuilder()
                .setId(id())
                .setWhen(Now.get(scheduledDeparture.getZone())
                            .asZonedDateTime())
                .build();
    }

    @React
    NoReaction to(BoardingStarted event) {
        builder().setWhenStarted(event.getWhen())
                 .setStatus(STARTED);
        return noReaction();
    }

    @Assign
    BoardingCompleted handle(CompleteBoarding command, CommandContext context) {
        var whenCompleted = now(context);
        builder().setWhenEnded(whenCompleted);
        return BoardingCompleted.newBuilder()
                .setId(command.getId())
                .setWhen(whenCompleted)
                .build();
    }

    @Command
    CancelBoarding handle(FlightCanceled event) {
        return CancelBoarding.newBuilder()
                .setId(event.getId())
                .build();
    }

    @Assign
    BoardingCanceled handle(CancelBoarding command, CommandContext context) {
        var whenCanceled = now(context);
        return BoardingCanceled.newBuilder()
                .setId(command.getId())
                .setWhen(whenCanceled)
                .build();
    }

    @React
    NoReaction on(BoardingCanceled event) {
        builder().setWhenEnded(event.getWhen());
        return noReaction();
    }

    private static ZonedDateTime now(CommandContext context) {
        return Now.get(context.getActorContext().getZoneId())
                  .asZonedDateTime();
    }
}
