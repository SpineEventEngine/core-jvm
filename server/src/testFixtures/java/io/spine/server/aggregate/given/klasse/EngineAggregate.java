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

package io.spine.server.aggregate.given.klasse;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.given.klasse.command.StartEngine;
import io.spine.server.aggregate.given.klasse.command.StopEngine;
import io.spine.server.aggregate.given.klasse.event.EmissionTestStarted;
import io.spine.server.aggregate.given.klasse.event.EmissionTestStopped;
import io.spine.server.aggregate.given.klasse.event.EngineStarted;
import io.spine.server.aggregate.given.klasse.event.EngineStopped;
import io.spine.server.aggregate.given.klasse.event.TankEmpty;
import io.spine.server.aggregate.given.klasse.rejection.EngineAlreadyStarted;
import io.spine.server.aggregate.given.klasse.rejection.EngineAlreadyStopped;
import io.spine.server.aggregate.given.klasse.rejection.Rejections;
import io.spine.server.command.Assign;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;

import static io.spine.server.aggregate.given.klasse.Engine.Status.STARTED;
import static io.spine.server.aggregate.given.klasse.Engine.Status.STOPPED;

/**
 * A engine that handles commands and reacts on domestic and external events.
 */
public class EngineAggregate extends Aggregate<EngineId, Engine, Engine.Builder> {

    @Assign
    EngineStarted handle(StartEngine command) throws EngineAlreadyStarted {
        var id = command.getId();
        if (state().getStatus() == STARTED) {
            throw EngineAlreadyStarted.newBuilder()
                    .setId(id)
                    .build();
        }
        var event = start(id);
        setStarted();
        return event;
    }

    @Assign
    EngineStopped handle(StopEngine command) throws EngineAlreadyStopped {
        var id = command.getId();
        if (state().getStatus() == STOPPED) {
            throw EngineAlreadyStopped.newBuilder()
                    .setId(id)
                    .build();
        }
        var event = stop(id);
        setStopped();
        return event;
    }

    /*
     * Domestic event reactions
     ****************************/

    @React
    EngineStopped on(TankEmpty event) {
        var stopped = stop(event.getId());
        setStopped();
        return stopped;
    }

    /*
     * External event reactions
     ****************************/

    @React
    NoReaction on(EmissionTestStarted event) {
        return noReaction();
    }

    @React
    NoReaction on(EmissionTestStopped event) {
        return noReaction();
    }

    /*
     * Domestic rejection reactions
     *
     * Since this class reacts on own rejections (which are derived from
     * RejectionThrowable and have the same names as corresponding rejection
     * message classes), we cannot import the nested classes because of
     * the name clash.
     *********************************************************************/

    @React
    NoReaction on(Rejections.EngineAlreadyStarted rejection) {
        return noReaction();
    }

    @React
    NoReaction on(Rejections.EngineAlreadyStopped rejection) {
        return noReaction();
    }

    /*
     * External rejection reactions
     *************************************/

    @React
    NoReaction on(Rejections.CannotStartEmissionTest rejection) {
        return noReaction();
    }

    /*
     * Utility methods for creating messages and updating state
     ************************************************************/

    private static EngineStarted start(EngineId id) {
        return EngineStarted.newBuilder()
                .setId(id)
                .build();
    }

    private static EngineStopped stop(EngineId id) {
        return EngineStopped.newBuilder()
                .setId(id)
                .build();
    }

    private void setStarted() {
        builder().setStatus(STARTED);
    }

    private void setStopped() {
        builder().setStatus(STOPPED);
    }
}
