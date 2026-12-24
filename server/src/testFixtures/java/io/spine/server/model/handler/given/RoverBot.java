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

package io.spine.server.model.handler.given;

import com.google.common.collect.ImmutableList;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.model.handler.given.command.Start;
import io.spine.server.model.handler.given.event.MovedEast;
import io.spine.server.model.handler.given.event.MovedNorth;
import io.spine.server.model.handler.given.event.MovedSouth;
import io.spine.server.model.handler.given.event.MovedWest;
import io.spine.server.model.handler.given.event.MovingEvent;
import io.spine.testing.TestValues;

import java.util.List;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A simple aggregate that generates several moves after
 * the {@link io.spine.server.model.handler.given.command.Start} command.
 */
public class RoverBot extends Aggregate<Integer, Position, Position.Builder> {

    @Assign
    List<MovingEvent> handle(Start command) {
        ImmutableList.Builder<MovingEvent> events = ImmutableList.builder();
        var numberOfMoves = command.getNumberOfMoves();
        for (var i = 0; i < numberOfMoves; i++) {
            events.add(nextMove());
        }
        return events.build();
    }

    /** Generates a random move event. */
    private MovingEvent nextMove() {
        var nextMove = TestValues.random(4);
        int id = id();
        return switch (nextMove) {
            case 0 -> {
                var e = MovedNorth.newBuilder()
                        .setBotId(id)
                        .build();
                builder().setId(e.getBotId())
                         .setY(currentY() + 1);
                yield e;
            }
            case 1 -> {
                var e = MovedEast.newBuilder()
                        .setBotId(id)
                        .build();
                builder().setId(e.getBotId())
                         .setX(currentX() + 1);
                yield e;
            }
            case 2 -> {
                var e = MovedSouth.newBuilder()
                        .setBotId(id)
                        .build();
                builder().setId(e.getBotId())
                         .setY(currentY() - 1);
                yield e;
            }
            case 3 -> {
                var e = MovedWest.newBuilder()
                        .setBotId(id)
                        .build();
                builder().setId(e.getBotId())
                         .setX(currentX() - 1);
                yield e;
            }
            default -> throw newIllegalStateException("Unable to create a move event for %d.",
                                                      nextMove);
        };
    }

    private int currentX() {
        return builder().getX();
    }

    private int currentY() {
        return builder().getY();
    }
}
