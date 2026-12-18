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

package io.spine.server.model.handler;

import io.spine.server.model.handler.given.RoverBot;
import io.spine.server.model.handler.given.command.Start;
import io.spine.testing.server.blackbox.BlackBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.TestValues.random;

@DisplayName("An aggregate class with a handler returning events via common interface should")
class MessageInterfaceResultTest {

    private BlackBox context;

    @BeforeEach
    void createContext() {
        context = BlackBox.singleTenantWith(RoverBot.class);
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    // The former "provide state events" case asserted that the concrete event types a handler
    // returns via a common interface (`List<MovingEvent>`) are exposed as the aggregate's state
    // events. Those concrete types used to be declared by `@Apply` appliers; since the
    // event-sourcing cutover removed appliers, they are no longer part of the static model, so the
    // case is obsolete. The runtime behavior — the handler producing the concrete events — is
    // covered by "dispatch the command" below.

    @Test
    @DisplayName("dispatch the command")
    void dispatching() {
        var numberOfMoves = random(1, 5);
        var command = Start.newBuilder()
                .setBotId(random(1, 7))
                .setNumberOfMoves(numberOfMoves)
                .build();
        context.receivesCommand(command);
        context.assertEvents()
               .hasSize(numberOfMoves);
    }
}
